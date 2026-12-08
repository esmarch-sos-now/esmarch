"""Phase 3: nearby verified responders and support requests ("Tìm kiếm người hỗ trợ").

Everything lives in Postgres (verified profiles, live presence, requests, invitations and photo metadata) and photos in
private object storage, so any number of stateless instances can serve it. A request's location, phone number,
description and photos are wiped when it completes, is cancelled or expires; expired rows are purged on each call.

Responders are reached two ways: the original bearer-token HTTP API (admin-enrolled, polling) and signed-in
users over `/api/support/me*`. A signed-in user becomes one by finishing the courses, applying (`apply`: a profile whose
id is the user id) and being verified by an admin; `me` reports where they are (`ResponderStatus`). A state change
queues a "something changed" signal (`_signal`) that is sent through Supabase Realtime once the HTTP request is done
(`app.core.db`). Signals carry no personal data: clients refetch over authenticated HTTP.

Dispatch, nearest first: a responder who is ready shares their position (with consent; it is kept only while they are
ready and wiped when they stop). A request from the app (`area` set) invites the ready, verified, qualified responders
within 5 km of the requester; if there are none, within 10 km, then 20 km (`DISPATCH_RINGS`). Only when nobody with a
known position is that close does it fall back to every ready responder, including those who share no position. The
ring used is kept in `radius` (0 = the fallback). A request without `area` (the legacy radius API) invites responders
whose last known position is within its radius.

Privacy: before accepting, a responder sees the situation, a short description, the distance from their own shared
position (rounded to 100 m; nothing when they share none) and the scene photos and video, as long as they were invited
and have not declined. The exact location and the requester's phone number go to the accepting responder only, and
once someone accepts, so do the photos and video. The responder's position is kept only while they are ready or
helping: it goes with their presence when they stop, and the helping position is wiped when the request ends. Once a
responder accepts, the requester also sees the courses that responder has completed (`completedCourses`), the same
record shown
on the responder's own profile.
"""

import hashlib
import hmac
import logging
import re
import uuid
from collections.abc import Iterator
from contextlib import contextmanager
from datetime import datetime, timedelta
from enum import StrEnum
from typing import Any

import httpx
from sqlalchemy import delete, func, update
from sqlalchemy.dialects.postgresql import insert
from sqlmodel import Session, col, select

from app.common import tokens
from app.common.checks import location, meters, need, require, reviewed, text
from app.common.checks import nearby as check_nearby
from app.core import clock, mailer
from app.core.config import get_settings
from app.core.errors import error
from app.core.supabase import SupabaseStorage, get_storage
from app.modules.auth.models import Account
from app.modules.auth.security import AuthUser
from app.modules.courses.schemas import CompletedCourseView
from app.modules.courses.service import course_service
from app.modules.districts import service as districts
from app.modules.guides.schemas import Audience
from app.modules.guides.service import catalog
from app.modules.support.models import Presence, Responder, Skill, SupportInvite, SupportPhoto, SupportRequest
from app.modules.support.schemas import (
    Availability,
    CreateSupportRequest,
    Enrollment,
    NearbyResponder,
    ResponderApplication,
)

log = logging.getLogger(__name__)

PRESENCE_TTL = timedelta(minutes=5)
REQUEST_TTL = timedelta(minutes=10)
_PHONE = r"\+?[0-9]{8,15}"
PHOTO_TYPES = {"image/jpeg", "image/png", "image/webp"}
VIDEO_TYPES = {"video/mp4", "video/webm", "video/quicktime"}
VIDEO_URL_SECONDS = 300  # signed video links handed to a responder
APPLICATION_SOURCE = "Applied after completing the courses: {courses}"
_EMAIL = r"[^@\s]+@[^@\s]+\.[^@\s]+"
MAX_PRESENCE = 1000
MAX_REQUESTS = 1000
DISPATCH_RINGS = (5_000, 10_000, 20_000)  # metres around the requester, tried in turn
EVERYWHERE = 0  # `radius` of a request that fell back to every ready responder


class ResponderStatus(StrEnum):
    """Where a signed-in user stands on the way to supporter mode (`me`)."""

    NONE = "none"  # no course lesson passed yet
    LEARNING = "learning"  # some lessons passed
    READY = "ready"  # every required course finished: may apply
    PENDING = "pending"  # applied, waiting for an admin
    VERIFIED = "verified"  # supporter mode
    SUSPENDED = "suspended"  # taken off by an admin


def _profile_status(profile: Responder, now: datetime) -> ResponderStatus | None:
    """The status a profile alone decides, or None for a profile that never applied (a former demo enrolment)."""
    if profile.suspended_at is not None:
        return ResponderStatus.SUSPENDED
    if reviewed(profile.verified_at, now):
        return ResponderStatus.VERIFIED
    if profile.applied_at is not None:
        return ResponderStatus.PENDING
    return None


class State(StrEnum):
    OPEN = "OPEN"
    ACCEPTED = "ACCEPTED"
    CANCELLED = "CANCELLED"
    COMPLETED = "COMPLETED"


def _rounded(d: float) -> int:
    return round(d / 100) * 100


def _course_dicts(courses: list[CompletedCourseView]) -> list[dict[str, Any]]:
    return [{"id": c.id, "title": c.title, "badge": c.badge, "completedAt": c.completed_at} for c in courses]


def _completed_courses(session: Session, user_id: str) -> list[dict[str, Any]]:
    """Finished courses for profile views ("Đã hoàn thành khóa ..."); camelCase like every dict in this module."""
    return _course_dicts(course_service.completed_courses(session, user_id))


def _client_hash(ip: str) -> str:
    """Keyed hash of the requester's IP: enough to count its open requests, useless to recover the address."""
    return hmac.new(get_settings().ip_hash_key.encode(), ip.encode(), hashlib.sha256).hexdigest()


@contextmanager
def _storage(missing: str) -> Iterator[None]:
    """Object storage failures as HTTP errors: a missing object is 404 (`missing`), anything else upstream is 502."""
    try:
        yield
    except KeyError:  # MemoryStorage (dev, tests)
        raise error(404, missing) from None
    except httpx.HTTPStatusError as e:
        if e.response.status_code in (400, 404):  # Supabase answers 400 "not_found" for a missing object
            raise error(404, missing) from e
        log.warning("object storage answered %d", e.response.status_code)
        raise error(502, "Media storage is unavailable. Please try again.") from e
    except httpx.HTTPError as e:
        log.warning("object storage unreachable", exc_info=True)
        raise error(502, "Media storage is unavailable. Please try again.") from e


def _phone(value: str | None) -> str:
    phone = re.sub(r"[\s.-]", "", text(value, 30, "contact phone"))
    require(re.fullmatch(_PHONE, phone) is not None, "Invalid contact phone.")
    return phone


def _email(value: str | None) -> str:
    email = text(value, 254, "email").lower()
    require(re.fullmatch(_EMAIL, email) is not None, "Email chưa đúng.")
    return email


def _supporter_link() -> str:
    return f"{get_settings().public_site_url.rstrip('/')}/app/san-sang-ho-tro"


def _mail_approved(profile: Responder) -> bool:
    return profile.notify_email is not None and mailer.send(
        profile.notify_email,
        "Bạn đã trở thành người hỗ trợ của SOS NOW",
        [
            f"Chào {profile.display_name},",
            "Đăng ký làm người hỗ trợ của bạn đã được duyệt. Cảm ơn bạn đã hoàn thành khóa sơ cứu và sẵn sàng giúp đỡ "
            "người khác.",
            'Hãy mở SOS NOW và bật "Sẵn sàng hỗ trợ" khi bạn có thể nhận yêu cầu từ người cần giúp ở gần.',
        ],
        ("Mở chế độ hỗ trợ", _supporter_link()),
    )


def _mail_rejected(email: str | None, name: str) -> bool:
    return email is not None and mailer.send(
        email,
        "Kết quả đăng ký người hỗ trợ SOS NOW",
        [
            f"Chào {name},",
            "Đăng ký làm người hỗ trợ của bạn chưa được duyệt lần này. Kết quả các khóa học của bạn vẫn được giữ, nên "
            "bạn có thể gửi đăng ký lại bất cứ lúc nào.",
        ],
        ("Xem đăng ký", _supporter_link()),
    )


def _signal(session: Session, kind: str, target: str, message: dict[str, Any]) -> None:
    """Queue a "changed" signal for `support:<kind>:<target>`; `get_session` sends it after the request."""
    session.info.setdefault("signals", []).append((f"support:{kind}:{target}", {"type": message["type"]}))


def _point(live: Presence | None) -> tuple[float, float] | None:
    """The responder's last position, if known (readiness alone shares none)."""
    if live is None or live.latitude is None or live.longitude is None:
        return None
    return live.latitude, live.longitude


def _video_path(request_id: str) -> str:
    """Fixed per request, so `_clear` removes it even when an upload was never confirmed."""
    return f"{request_id}/video"


def _media_type(content_type: str | None) -> str:
    return (content_type or "").split(";")[0].strip().lower()


def _count(session: Session, column) -> int:
    return session.exec(select(func.count()).select_from(column.class_)).one()


class SupportService:
    # ---- helpers ------------------------------------------------------------------------------
    def _admin(self, credential: str | None, user: AuthUser | None = None) -> None:
        """Responder administration: a signed-in ADMIN account (role read from the database by `auth.deps`), or the
        shared X-Admin-Token for scripts."""
        if user is not None and user.is_admin:
            return
        admin = get_settings().support_admin_token
        if len(admin) < 32:
            raise error(503, "Responder administration is not configured.")
        if not tokens.equal(admin, credential):
            raise error(401, "Invalid administrator credential.")

    def _authenticate(self, session: Session, authorization: str | None) -> Responder:
        profile = session.exec(
            select(Responder).where(Responder.token_hash == tokens.bearer_hash(authorization))
        ).first()
        if profile is None:
            raise error(401, "Invalid responder token.")
        if not reviewed(profile.verified_at, clock.now()):
            raise error(403, "Responder qualification is not verified.")
        return profile

    def profile_for_user(self, session: Session, user_id: str) -> Responder:
        """The responder profile of a signed-in user (its id is the user id)."""
        profile = session.get(Responder, user_id)
        if profile is None:
            raise error(404, "You are not registered as a responder.")
        if not reviewed(profile.verified_at, clock.now()):
            raise error(403, "Responder qualification is not verified.")
        return profile

    def _find(self, session: Session, request_id: str) -> SupportRequest:
        ticket = session.get(SupportRequest, request_id)
        if ticket is None:
            raise error(404, "Support request not found or expired.")
        return ticket

    def _owned(self, session: Session, authorization: str | None, request_id: str) -> SupportRequest:
        digest = tokens.bearer_hash(authorization)
        ticket = self._find(session, request_id)
        if not tokens.equal(digest, ticket.owner_hash):
            raise error(401, "Invalid requester token.")
        return ticket

    def _presence(self, session: Session, responder_id: str) -> Presence | None:
        live = session.get(Presence, responder_id)
        return live if live is not None and live.expires_at > clock.now() else None

    def _invited(self, session: Session, request_id: str) -> set[str]:
        rows = session.exec(
            select(SupportInvite.responder_id).where(
                SupportInvite.request_id == request_id, col(SupportInvite.declined).is_(False)
            )
        ).all()
        return set(rows)

    def _photo_count(self, session: Session, request_id: str) -> int:
        return self._photo_counts(session, [request_id]).get(request_id, 0)

    def _photo_counts(self, session: Session, request_ids: list[str]) -> dict[str, int]:
        """Photos per request, for many requests in one query (requests without photos are missing)."""
        if not request_ids:
            return {}
        rows = session.exec(
            select(SupportPhoto.request_id, func.count())
            .where(col(SupportPhoto.request_id).in_(request_ids))
            .group_by(col(SupportPhoto.request_id))
        ).all()
        return dict(rows)

    def _ready(self, profile: Responder, now: datetime, skill: Skill, audience: Audience) -> bool:
        """Verified and qualified for a request of this skill and audience."""
        return (
            reviewed(profile.verified_at, now)
            and skill.value in profile.skills
            and (audience == Audience.ADULT or Skill.PEDIATRIC.value in profile.skills)
        )

    def _nearest_ready(
        self, session: Session, lat: float, lng: float, skill: Skill, audience: Audience
    ) -> tuple[list[str], int]:
        """App requests: the ready, qualified responders within the smallest ring that has any (nearest first), and the
        ring. With nobody close enough, every ready responder (including those sharing no position) and EVERYWHERE."""
        now = clock.now()
        rows = session.exec(
            select(Responder, Presence).join(Presence, col(Presence.responder_id) == col(Responder.id))
        ).all()
        ready = [(p, live) for p, live in rows if live.expires_at > now and self._ready(p, now, skill, audience)]
        located = sorted((meters(lat, lng, *here), p.id) for p, live in ready if (here := _point(live)) is not None)
        for ring in DISPATCH_RINGS:
            within = [rid for d, rid in located if d <= ring]
            if within:
                return within, ring
        return sorted(p.id for p, _ in ready), EVERYWHERE

    def _eligible(self, profile: Responder, ticket: SupportRequest) -> bool:
        return ticket.skill in profile.skills and (
            ticket.audience == Audience.ADULT or Skill.PEDIATRIC.value in profile.skills
        )

    def _responder_view(
        self, session: Session, t: SupportRequest, live: Presence | None, accepted: bool, photos: int | None = None
    ) -> dict:
        view: dict[str, Any] = {
            "id": t.id,
            "status": t.state,
            "scenarioId": t.scenario_id,
            "audience": t.audience,
            "expiresAt": t.expires_at,
            "situation": t.situation,
            "description": t.description,
            "photoCount": self._photo_count(session, t.id) if photos is None else photos,
            "hasVideo": t.video_type is not None,
        }
        if accepted:
            view["latitude"], view["longitude"] = t.latitude, t.longitude
            view["contactPhone"] = t.contact_phone
        elif (here := _point(live)) is not None and t.latitude is not None and t.longitude is not None:
            view["approximateDistanceMeters"] = _rounded(meters(*here, t.latitude, t.longitude))
        return view

    def _requester_view(self, session: Session, t: SupportRequest, responder: Responder | None) -> dict[str, Any]:
        view: dict[str, Any] = {
            "id": t.id,
            "status": t.state,
            "expiresAt": t.expires_at,
            "invitedCount": len(self._invited(session, t.id)),
            "photoCount": self._photo_count(session, t.id),
            "hasVideo": t.video_type is not None,
            "dispatchConnected": False,
            "emergencyNumber": "115",
        }
        if t.state == State.ACCEPTED and responder is not None:
            info: dict[str, Any] = {
                "id": responder.id,
                "displayName": responder.display_name,
                "contactPhone": responder.contact_phone,
                "completedCourses": _completed_courses(session, responder.id),
            }
            here = _point(self._presence(session, responder.id))
            if here is not None:
                info["latitude"], info["longitude"] = here
                if t.latitude is not None and t.longitude is not None:
                    info["distanceMeters"] = round(meters(*here, t.latitude, t.longitude))
            view["responder"] = info
        return view

    def _clear(self, session: Session, t: SupportRequest) -> None:
        """Drop everything personal: location, phone number, description, photos, video and invitations, and the
        helping responder's position (it was only shared for this request)."""
        if t.accepted_by:
            session.exec(
                update(Presence)  # type: ignore[call-overload]
                .where(col(Presence.responder_id) == t.accepted_by)
                .values(latitude=None, longitude=None)
            )
        t.latitude = t.longitude = t.contact_phone = t.description = t.video_type = None
        paths = [p.path for p in session.exec(select(SupportPhoto).where(SupportPhoto.request_id == t.id)).all()]
        paths.append(_video_path(t.id))  # deleting a missing object is a no-op
        session.exec(delete(SupportPhoto).where(col(SupportPhoto.request_id) == t.id))
        session.exec(delete(SupportInvite).where(col(SupportInvite.request_id) == t.id))
        session.add(t)
        try:
            get_storage().delete(paths)
        except Exception:
            log.warning("could not delete %d request photo(s) from storage", len(paths), exc_info=True)

    def purge(self, session: Session) -> None:
        """Remove expired presence and requests with everything personal in them (`_clear`, in bulk). Cheap, run at
        the start of each call: a fixed number of queries however many requests expired."""
        now = clock.now()
        session.exec(delete(Presence).where(col(Presence.expires_at) <= now))
        expired = session.exec(select(SupportRequest).where(SupportRequest.expires_at <= now)).all()
        if not expired:
            session.commit()
            return
        ids = [t.id for t in expired]
        invited: dict[str, set[str]] = {}
        for request_id, responder_id in session.exec(
            select(SupportInvite.request_id, SupportInvite.responder_id).where(col(SupportInvite.request_id).in_(ids))
        ).all():
            invited.setdefault(request_id, set()).add(responder_id)
        for t in expired:
            if t.state in (State.OPEN, State.ACCEPTED):
                gone = {"type": "request.expired", "requestId": t.id}
                _signal(session, "request", t.id, gone)
                for rid in invited.get(t.id, set()) | ({t.accepted_by} if t.accepted_by else set()):
                    _signal(session, "responder", rid, gone)
        helpers = [t.accepted_by for t in expired if t.accepted_by]
        if helpers:  # their position was only shared for these requests
            session.exec(
                update(Presence)  # type: ignore[call-overload]
                .where(col(Presence.responder_id).in_(helpers))
                .values(latitude=None, longitude=None)
            )
        paths = list(session.exec(select(SupportPhoto.path).where(col(SupportPhoto.request_id).in_(ids))).all())
        paths += [_video_path(rid) for rid in ids]  # deleting a missing object is a no-op
        # Photos and invitations go with their request (ON DELETE CASCADE).
        session.exec(delete(SupportRequest).where(col(SupportRequest.id).in_(ids)))  # type: ignore[call-overload]
        session.commit()
        try:
            get_storage().delete(paths)
        except Exception:
            log.warning("could not delete %d expired request file(s) from storage", len(paths), exc_info=True)

    # ---- admin --------------------------------------------------------------------------------
    def enroll(self, session: Session, credential: str | None, e: Enrollment) -> dict:
        self._admin(credential)
        display_name = text(e.display_name, 100, "display name")
        phone = text(e.contact_phone, 30, "contact phone")
        require(re.fullmatch(_PHONE, phone) is not None, "Invalid contact phone.")
        skills = need(e.skills or None, "Verified skills are required.")
        require(reviewed(e.verified_at, clock.now()), "Completed qualification verification is required.")
        source = text(e.verification_source, 1000, "qualification verification source")
        if _count(session, Responder.id) >= 10_000:
            raise error(503, "Responder catalog capacity reached.")
        rid, token = str(uuid.uuid4()), tokens.issue()
        session.add(
            Responder(
                id=rid,
                display_name=display_name,
                contact_phone=phone,
                skills=sorted({s.value for s in skills}),
                verified_at=e.verified_at,
                verification_source=source,
                token_hash=tokens.hash_token(token),
            )
        )
        session.commit()
        return {"responderId": rid, "accessToken": token, "tokenType": "Bearer", "showTokenOnce": True}

    def withdraw(self, session: Session, rid: str) -> None:
        """Takes a responder off duty now: no presence, no invitations, and a request it accepted is cancelled (its
        personal data wiped). The caller commits."""
        session.exec(delete(Presence).where(col(Presence.responder_id) == rid))
        session.exec(delete(SupportInvite).where(col(SupportInvite.responder_id) == rid))
        accepted = select(SupportRequest).where(
            SupportRequest.accepted_by == rid, SupportRequest.state == State.ACCEPTED
        )
        for t in session.exec(accepted).all():
            t.state = State.CANCELLED
            self._clear(session, t)
            _signal(session, "request", t.id, {"type": "request.cancelled", "requestId": t.id})
        _signal(session, "responder", rid, {"type": "request.cancelled"})

    def revoke(self, session: Session, credential: str | None, rid: str, user: AuthUser | None = None) -> None:
        """Deletes a responder profile. Allowed with X-Admin-Token or as a signed-in ADMIN account (the admin page)."""
        self._admin(credential, user)
        self.purge(session)
        profile = session.get(Responder, rid)
        if profile is None:
            raise error(404, "Responder not found.")
        rejected = _profile_status(profile, clock.now()) is ResponderStatus.PENDING
        email, name = profile.notify_email, profile.display_name  # read before the row is gone
        self.withdraw(session, rid)
        session.delete(profile)
        session.commit()
        if rejected:  # an application turned down: tell the applicant they may apply again
            _mail_rejected(email, name)

    def _admin_view(
        self, profile: Responder, account: Account | None, online: bool, completed: list[dict[str, Any]]
    ) -> dict[str, Any]:
        return {
            "id": profile.id,
            "displayName": profile.display_name,
            "contactPhone": profile.contact_phone,
            "skills": sorted(profile.skills),
            "verified": reviewed(profile.verified_at, clock.now()),
            "verifiedAt": profile.verified_at,
            "status": _profile_status(profile, clock.now()),
            "appliedAt": profile.applied_at,
            "completedCourses": completed,
            "notifyEmail": profile.notify_email,
            "notifiedAt": profile.notified_at,
            "verificationSource": profile.verification_source,
            "online": online,
            # Self-enrolled responders share their id with the account; admin-enrolled ones have no account.
            "account": None
            if account is None
            else {
                "id": account.id,
                "phone": account.phone,
                "email": account.email,
                "displayName": account.display_name,
            },
        }

    def admin_list(self, session: Session, user: AuthUser) -> list[dict[str, Any]]:
        """Every responder profile for the admin page, with its linked account and whether it is on duty."""
        self._admin(None, user)
        self.purge(session)
        # A profile that never applied (a former demo enrolment) is not a responder yet: nothing to review.
        profiles = [
            p
            for p in session.exec(select(Responder).order_by(col(Responder.display_name))).all()
            if _profile_status(p, clock.now()) is not None
        ]
        ids = [p.id for p in profiles]
        if not ids:
            return []
        accounts = {a.id: a for a in session.exec(select(Account).where(col(Account.id).in_(ids))).all()}
        online = set(session.exec(select(Presence.responder_id).where(col(Presence.responder_id).in_(ids))).all())
        completed = course_service.completed_courses_for(session, ids)
        return [
            self._admin_view(p, accounts.get(p.id), p.id in online, _course_dicts(completed.get(p.id, [])))
            for p in profiles
        ]

    def admin_update(
        self, session: Session, user: AuthUser, rid: str, verified: bool | None, skills: list[Skill] | None
    ) -> dict[str, Any]:
        """Approves an application or reinstates a responder (verified=True), suspends one (verified=False), or
        changes its skills. Rejecting an application is deleting the profile (`revoke`): the user may apply again."""
        self._admin(None, user)
        profile = session.get(Responder, rid)
        if profile is None:
            raise error(404, "Responder not found.")
        if skills is not None:
            profile.skills = sorted({s.value for s in need(skills or None, "Verified skills are required.")})
        if verified is False:
            profile.verified_at = None
            profile.suspended_at = clock.now()
            self.withdraw(session, rid)
        elif verified and not reviewed(profile.verified_at, clock.now()):
            approving = _profile_status(profile, clock.now()) is ResponderStatus.PENDING
            profile.verified_at = clock.now()
            profile.suspended_at = None
            if approving:
                profile.welcomed_at = None  # the "you are a supporter now" message on the user's next visit
                session.commit()  # approved even if the email cannot be sent
                if _mail_approved(profile):
                    profile.notified_at = clock.now()
        session.commit()
        online = self._presence(session, rid) is not None
        return self._admin_view(profile, session.get(Account, rid), online, _completed_courses(session, rid))

    def rotate(self, session: Session, credential: str | None, rid: str) -> dict:
        self._admin(credential)
        profile = session.get(Responder, rid)
        if profile is None:
            raise error(404, "Responder not found.")
        token = tokens.issue()
        profile.token_hash = tokens.hash_token(token)
        session.exec(delete(Presence).where(col(Presence.responder_id) == rid))
        session.commit()
        return {"responderId": rid, "accessToken": token, "tokenType": "Bearer", "showTokenOnce": True}

    # ---- signed-in users: courses -> application -> admin verification ----------------------------
    def apply(self, session: Session, user: AuthUser, body: ResponderApplication) -> dict:
        """Applies to become a responder once every required course is finished. The callback number is the account's
        verified phone (sign-in is by phone number). The profile then waits for an admin (`admin_update`)."""
        require(body.commitment, "Hãy xác nhận cam kết của người hỗ trợ.")
        profile = session.get(Responder, user.id)
        status = None if profile is None else _profile_status(profile, clock.now())
        if status is ResponderStatus.SUSPENDED:
            raise error(403, "Tài khoản người hỗ trợ đang bị tạm khoá.")
        if status is ResponderStatus.VERIFIED:
            raise error(409, "Bạn đã là người hỗ trợ.")
        if not course_service.requirement(session, user.id)["complete"]:
            raise error(409, "Hãy hoàn thành các khoá học trước khi đăng ký.")
        if not user.phone:
            raise error(409, "Tài khoản chưa có số điện thoại đã xác minh.")
        phone = _phone(user.phone)
        email = _email(body.email)
        name = text((body.display_name or user.display_name or "").strip() or "Người hỗ trợ", 100, "display name")
        finished = ", ".join(
            f"{c['id']} ({c['completedAt'].date().isoformat()})" for c in _completed_courses(session, user.id)
        )
        source = text(APPLICATION_SOURCE.format(courses=finished), 1000, "verification source")
        if profile is None:
            if _count(session, Responder.id) >= 10_000:
                raise error(503, "Responder catalog capacity reached.")
            profile = Responder(
                id=user.id,
                display_name=name,
                contact_phone=phone,
                skills=sorted([Skill.FIRST_AID.value, Skill.CPR.value]),
                verification_source=source,
                token_hash=tokens.hash_token(tokens.issue()),  # unused: this profile signs in with the account
            )
            session.add(profile)
        profile.display_name, profile.contact_phone, profile.verification_source = name, phone, source
        profile.notify_email = email
        if profile.applied_at is None:
            profile.applied_at = clock.now()
        session.commit()
        return self.me(session, user)

    def me(self, session: Session, user: AuthUser) -> dict:
        """The signed-in user's way to supporter mode: status, course progress and, once applied, the profile."""
        profile = session.get(Responder, user.id)
        requirement = course_service.requirement(session, user.id)
        status = None if profile is None else _profile_status(profile, clock.now())
        if status is None:
            if requirement["complete"]:
                status = ResponderStatus.READY
            elif requirement["done"] > 0:
                status = ResponderStatus.LEARNING
            else:
                status = ResponderStatus.NONE
        view: dict[str, Any] = {
            "status": status,
            "courseProgress": requirement,
            "completedCourses": _completed_courses(session, user.id),
            "accountPhone": user.phone,
            "accountEmail": user.email or None,
        }
        if profile is not None and status in (
            ResponderStatus.PENDING,
            ResponderStatus.VERIFIED,
            ResponderStatus.SUSPENDED,
        ):
            view |= {
                "displayName": profile.display_name,
                "contactPhone": profile.contact_phone,
                "skills": sorted(profile.skills),
                "appliedAt": profile.applied_at,
                "notifyEmail": profile.notify_email,
                "available": self._presence(session, profile.id) is not None,
                # Approved since the user last looked: the site says so once (`welcome` records that it did).
                "justVerified": status is ResponderStatus.VERIFIED and profile.welcomed_at is None,
            }
        return view

    def welcome(self, session: Session, user: AuthUser) -> None:
        """The user has seen the "you are a supporter now" message."""
        profile = session.get(Responder, user.id)
        if profile is not None and profile.welcomed_at is None:
            profile.welcomed_at = clock.now()
            session.commit()

    # ---- responders (shared core: by profile) --------------------------------------------------
    def go_available(
        self, session: Session, profile: Responder, lat: float | None = None, lng: float | None = None
    ) -> dict:
        """Ready for requests. The position (shared with consent, refreshed by the keep-alive) puts the responder in
        the nearest-first dispatch and gives them distances; without one they are only called when nobody near is."""
        self.purge(session)
        if lat is not None and lng is not None:
            location(lat, lng)
        current = session.get(Presence, profile.id)
        if current is None and _count(session, Presence.responder_id) >= MAX_PRESENCE:
            raise error(503, "Live responder capacity reached.")
        if lat is None or lng is None:  # a keep-alive must not wipe the position shared while helping
            lat, lng = (current.latitude, current.longitude) if current is not None else (None, None)
        expires = clock.now() + PRESENCE_TTL
        live = Presence(responder_id=profile.id, latitude=lat, longitude=lng, expires_at=expires)
        session.merge(live)
        session.commit()
        self._invite_to_open(session, profile, live)
        session.commit()
        return {"available": True, "expiresAt": expires, "refreshAfterSeconds": 120}

    def go_unavailable(self, session: Session, responder_id: str) -> dict:
        session.exec(delete(Presence).where(col(Presence.responder_id) == responder_id))
        session.commit()
        return {"available": False}

    def _invite_to_open(self, session: Session, profile: Responder, live: Presence) -> None:
        """A responder who becomes available (or moves) also gets the open requests already waiting near them: within
        the request's ring (app requests reach out to the largest ring for late joiners), any request that fell back to
        everyone, and legacy radius requests within their radius."""
        known = set(session.exec(select(SupportInvite.request_id).where(SupportInvite.responder_id == profile.id)))
        here = _point(live)
        for t in session.exec(select(SupportRequest).where(SupportRequest.state == State.OPEN)).all():
            if t.id in known or not self._eligible(profile, t):
                continue
            everywhere = t.area is not None and t.radius == EVERYWHERE
            reach = DISPATCH_RINGS[-1] if t.area is not None else t.radius
            near = (
                here is not None
                and t.latitude is not None
                and t.longitude is not None
                and meters(*here, t.latitude, t.longitude) <= reach
            )
            if not (everywhere or near):
                continue
            session.add(SupportInvite(request_id=t.id, responder_id=profile.id))
            _signal(session, "responder", profile.id, {"type": "request.new"})
            _signal(session, "request", t.id, {"type": "request.invited"})

    def update_location(self, session: Session, responder_id: str, lat: float, lng: float) -> None:
        """Live position: refreshes presence and, while helping, moves the responder on the requester's map."""
        location(lat, lng)
        live = self._presence(session, responder_id)
        helping = session.exec(
            select(SupportRequest).where(
                SupportRequest.accepted_by == responder_id, SupportRequest.state == State.ACCEPTED
            )
        ).all()
        if live is None and not helping:
            return  # not available: a stray update must not make anyone available
        session.merge(
            Presence(responder_id=responder_id, latitude=lat, longitude=lng, expires_at=clock.now() + PRESENCE_TTL)
        )
        session.commit()
        for t in helping:
            _signal(session, "request", t.id, {"type": "responder.location"})

    def requests_for(self, session: Session, profile: Responder) -> list[dict]:
        self.purge(session)
        live = self._presence(session, profile.id)
        rows: list[tuple[SupportRequest, bool]] = [
            (t, True)
            for t in session.exec(
                select(SupportRequest).where(
                    SupportRequest.accepted_by == profile.id, SupportRequest.state == State.ACCEPTED
                )
            ).all()
        ]
        if live is not None:
            invited = session.exec(
                select(SupportRequest)
                .join(SupportInvite, col(SupportInvite.request_id) == col(SupportRequest.id))
                .where(
                    SupportInvite.responder_id == profile.id,
                    col(SupportInvite.declined).is_(False),
                    SupportRequest.state == State.OPEN,
                )
            ).all()
            rows.extend((t, False) for t in invited)
        rows.sort(key=lambda row: row[0].id)
        photos = self._photo_counts(session, [t.id for t, _ in rows])
        return [self._responder_view(session, t, live, accepted, photos.get(t.id, 0)) for t, accepted in rows]

    def accept_for(self, session: Session, profile: Responder, request_id: str) -> dict:
        self.purge(session)
        ticket = self._find(session, request_id)
        invite = session.get(SupportInvite, (request_id, profile.id))
        if invite is None or invite.declined:
            raise error(403, "Responder was not invited.")
        if ticket.state != State.OPEN:
            raise error(409, "Support request is no longer open.")
        live = self._presence(session, profile.id)
        if live is None or not self._eligible(profile, ticket):
            raise error(409, "Responder is not currently eligible.")
        # One conditional UPDATE decides a race between responders: only the first sees a row change.
        won = session.execute(
            update(SupportRequest)
            .where(col(SupportRequest.id) == request_id, col(SupportRequest.state) == State.OPEN)
            .values(state=State.ACCEPTED, accepted_by=profile.id)
        )
        if won.rowcount != 1:  # type: ignore[attr-defined]
            session.rollback()
            raise error(409, "Support request is no longer open.")
        session.commit()
        session.refresh(ticket)
        _signal(session, "request", request_id, {"type": "request.accepted"})
        for other in self._invited(session, request_id) - {profile.id}:
            _signal(session, "responder", other, {"type": "request.taken"})
        return {
            **self._responder_view(session, ticket, live, True),
            "dispatchConnected": False,
            "emergencyNumber": "115",
        }

    def decline_for(self, session: Session, responder_id: str, request_id: str) -> None:
        ticket = self._find(session, request_id)
        invite = session.get(SupportInvite, (request_id, responder_id))
        if ticket.state != State.OPEN or invite is None or invite.declined:
            return
        invite.declined = True
        session.add(invite)
        session.commit()
        _signal(session, "request", request_id, {"type": "request.invited"})

    def complete_for(self, session: Session, responder_id: str, request_id: str) -> None:
        self.purge(session)
        ticket = self._find(session, request_id)
        if ticket.accepted_by != responder_id:
            raise error(403, "Only the accepting responder can complete this request.")
        if ticket.state != State.ACCEPTED:
            raise error(409, "Request is not accepted.")
        ticket.state = State.COMPLETED
        self._clear(session, ticket)
        session.commit()
        _signal(session, "request", request_id, {"type": "request.completed"})

    # ---- responders (original bearer-token API) ------------------------------------------------
    def available(self, session: Session, authorization: str | None, a: Availability) -> dict:
        profile = self._authenticate(session, authorization)
        if not a.available:
            return self.go_unavailable(session, profile.id)
        consent = "Location consent and coordinates are required to become available."
        require(a.consent_to_location_use, consent)
        return self.go_available(session, profile, need(a.latitude, consent), need(a.longitude, consent))

    def nearby(
        self, session: Session, lat: float, lng: float, radius: int, limit: int, skill: Skill, audience: Audience
    ) -> list[NearbyResponder]:
        check_nearby(lat, lng, radius, limit)
        self.purge(session)
        now = clock.now()
        found: list[tuple[float, Responder]] = []
        rows = session.exec(
            select(Responder, Presence).join(Presence, col(Presence.responder_id) == col(Responder.id))
        ).all()
        for p, live in rows:
            here = _point(live)
            if here is None or live.expires_at <= now or not self._ready(p, now, skill, audience):
                continue
            d = meters(lat, lng, *here)
            if d <= radius:
                found.append((d, p))
        found.sort(key=lambda c: (c[0], c[1].id))
        return [
            NearbyResponder(
                responder_id=p.id,
                display_name=p.display_name,
                skills=sorted(p.skills),
                approximate_distance_meters=_rounded(d),
            )
            for d, p in found[:limit]
        ]

    def inbox(self, session: Session, authorization: str | None) -> list[dict]:
        return self.requests_for(session, self._authenticate(session, authorization))

    def accept(self, session: Session, authorization: str | None, request_id: str) -> dict:
        return self.accept_for(session, self._authenticate(session, authorization), request_id)

    def complete(self, session: Session, authorization: str | None, request_id: str) -> None:
        self.complete_for(session, self._authenticate(session, authorization).id, request_id)

    # ---- requesters ---------------------------------------------------------------------------
    def create(self, session: Session, r: CreateSupportRequest, client: str = "unknown") -> dict:
        consent = "Explicit consent to share location with the accepting responder is required."
        require(r.share_location_with_accepted_responder, consent)
        lat, lng = need(r.latitude, consent), need(r.longitude, consent)
        audience = r.audience or Audience.ADULT
        if r.scenario_id is not None:
            catalog.get(r.scenario_id, r.locale, audience)
        skill = Skill.CPR if r.scenario_id == "cardiac" else Skill.FIRST_AID
        radius = r.radius or get_settings().support_radius_meters
        check_nearby(lat, lng, radius, 5)
        phone = _phone(r.contact_phone) if r.contact_phone is not None else None
        situation = text(r.situation, 60, "situation") if r.situation else None
        description = text(r.description, 500, "description") if r.description else None
        area = districts.canonical(r.area) if r.area is not None else None
        require(r.area is None or area is not None, "Choose an incident area from /api/districts.")
        self.purge(session)
        if area is not None:
            candidates, radius = self._nearest_ready(session, lat, lng, skill, audience)
        else:
            candidates = [c.responder_id for c in self.nearby(session, lat, lng, radius, 5, skill, audience)]
        if not candidates:
            raise error(409, "No verified available responders right now.")
        client_hash = _client_hash(client)
        mine = session.exec(
            select(func.count())
            .select_from(SupportRequest)
            .where(
                SupportRequest.client_hash == client_hash,
                col(SupportRequest.state).in_([State.OPEN, State.ACCEPTED]),
            )
        ).one()
        if mine >= get_settings().support_open_requests_per_client:
            raise error(429, "Too many open support requests from this connection. Cancel one or wait for it to end.")
        if _count(session, SupportRequest.id) >= MAX_REQUESTS:
            raise error(503, "Support request capacity reached.")
        rid, token = str(uuid.uuid4()), tokens.issue()
        ticket = SupportRequest(
            id=rid,
            owner_hash=tokens.hash_token(token),
            scenario_id=r.scenario_id,
            audience=audience.value,
            skill=skill.value,
            state=State.OPEN,
            expires_at=clock.now() + REQUEST_TTL,
            radius=radius,
            latitude=lat,
            longitude=lng,
            contact_phone=phone,
            situation=situation,
            description=description,
            area=area,
            client_hash=client_hash,
        )
        session.add(ticket)
        session.flush()
        for responder_id in candidates:
            session.add(SupportInvite(request_id=rid, responder_id=responder_id))
        session.commit()
        for responder_id in candidates:
            _signal(session, "responder", responder_id, {"type": "request.new"})
        return {
            "id": rid,
            "status": ticket.state,
            "requesterToken": token,
            "expiresAt": ticket.expires_at,
            "invitedCount": len(candidates),
            "delivery": "RESPONDER_PUSH" if get_settings().realtime_configured else "RESPONDER_POLLING",
            "dispatchConnected": False,
            "emergencyNumber": "115",
        }

    def state(self, session: Session, authorization: str | None, request_id: str) -> dict:
        self.purge(session)
        return self.requester_state(session, self._owned(session, authorization, request_id))

    def requester_state(self, session: Session, ticket: SupportRequest) -> dict:
        responder = session.get(Responder, ticket.accepted_by) if ticket.accepted_by else None
        return self._requester_view(session, ticket, responder)

    def cancel(self, session: Session, authorization: str | None, request_id: str) -> None:
        self.purge(session)
        ticket = self._owned(session, authorization, request_id)
        if ticket.state == State.COMPLETED:
            raise error(409, "Request is already completed.")
        notified = set(session.exec(select(SupportInvite.responder_id).where(SupportInvite.request_id == request_id)))
        if ticket.accepted_by:
            notified.add(ticket.accepted_by)
        ticket.state = State.CANCELLED
        self._clear(session, ticket)
        session.commit()
        for responder_id in notified:
            _signal(session, "responder", responder_id, {"type": "request.cancelled"})

    # ---- photos -------------------------------------------------------------------------------
    def add_photo(
        self, session: Session, authorization: str | None, request_id: str, content_type: str | None, data: bytes
    ) -> dict:
        s = get_settings()
        self.purge(session)
        ticket = self._owned(session, authorization, request_id)
        if ticket.state not in (State.OPEN, State.ACCEPTED):
            raise error(409, "Support request is no longer active.")
        require(content_type in PHOTO_TYPES, "Photos must be JPEG, PNG or WebP.")
        require(0 < len(data) <= s.support_photo_max_bytes, "Photo is empty or too large.")
        if self._photo_count(session, request_id) >= s.support_max_photos:
            raise error(409, "Photo limit reached.")
        session.commit()  # no transaction stays open during the upload
        photo_id = str(uuid.uuid4())
        path = f"{request_id}/{photo_id}"
        storage = get_storage()
        with _storage("Support request not found or expired."):
            storage.put(path, data, str(content_type))
        # Uploads to one request take turns from here (row lock), so the count and the slot cannot go stale; the
        # unique (request_id, position) constraint backs that up.
        ticket = session.get(SupportRequest, request_id, with_for_update=True, populate_existing=True)
        count = self._photo_count(session, request_id) if ticket is not None else 0
        added = None
        if ticket is not None and ticket.state in (State.OPEN, State.ACCEPTED) and count < s.support_max_photos:
            added = session.exec(
                insert(SupportPhoto)  # type: ignore[call-overload]
                .values(id=photo_id, request_id=request_id, position=count, content_type=str(content_type), path=path)
                .on_conflict_do_nothing(index_elements=["request_id", "position"])
                .returning(col(SupportPhoto.id))
            ).first()
        session.commit()
        if added is None:
            try:
                storage.delete([path])
            except Exception:
                log.warning("could not delete a rejected request photo from storage", exc_info=True)
            if ticket is None or ticket.state not in (State.OPEN, State.ACCEPTED):
                raise error(409, "Support request is no longer active.")
            raise error(409, "Photo limit reached.")
        self._media_changed(session, ticket)
        return {"photoCount": count + 1}

    def _media_changed(self, session: Session, ticket: SupportRequest) -> None:
        """A photo or the video arrived after the offer went out: whoever can see the request refetches it."""
        if ticket.state == State.ACCEPTED and ticket.accepted_by:
            _signal(session, "responder", ticket.accepted_by, {"type": "request.detail"})
        elif ticket.state == State.OPEN:
            for responder_id in self._invited(session, ticket.id):
                _signal(session, "responder", responder_id, {"type": "request.detail"})

    def _may_view_media(self, session: Session, ticket: SupportRequest, responder_id: str) -> None:
        """Invited responders (who have not declined) see the scene while the request is open, so they can decide;
        once someone accepts, only that responder does."""
        if ticket.state == State.ACCEPTED and ticket.accepted_by == responder_id:
            return
        if ticket.state == State.OPEN and responder_id in self._invited(session, ticket.id):
            return
        raise error(403, "Only invited responders can see the scene photos and video.")

    def photo_for(self, session: Session, responder_id: str, request_id: str, index: int) -> tuple[str, bytes]:
        self.purge(session)
        ticket = self._find(session, request_id)
        self._may_view_media(session, ticket, responder_id)
        photo = session.exec(
            select(SupportPhoto).where(SupportPhoto.request_id == request_id, SupportPhoto.position == index)
        ).first()
        if photo is None:
            raise error(404, "Photo not found.")
        with _storage("Photo not found."):
            return photo.content_type, get_storage().get(photo.path)

    # ---- video --------------------------------------------------------------------------------
    # With Supabase Storage: `video_upload` hands the requester a signed upload token for "<id>/video", the browser
    # uploads straight to Storage, and `confirm_video` checks type and size before responders see it. Without it (local
    # dev, tests) the browser posts the file to `add_video` instead.
    def _active_owned(self, session: Session, authorization: str | None, request_id: str) -> SupportRequest:
        self.purge(session)
        ticket = self._owned(session, authorization, request_id)
        if ticket.state not in (State.OPEN, State.ACCEPTED):
            raise error(409, "Support request is no longer active.")
        return ticket

    def video_upload(self, session: Session, authorization: str | None, request_id: str) -> dict:
        ticket = self._active_owned(session, authorization, request_id)
        storage = get_storage()
        if not isinstance(storage, SupabaseStorage):
            return {"mode": "backend", "maxBytes": get_settings().support_video_max_bytes}
        path = _video_path(ticket.id)
        with _storage("Support request not found or expired."):
            token = storage.signed_upload(path)
        return {
            "mode": "signed",
            "bucket": storage.bucket,
            "path": path,
            "token": token,
            "maxBytes": get_settings().support_video_max_bytes,
        }

    def confirm_video(self, session: Session, authorization: str | None, request_id: str) -> dict:
        ticket = self._active_owned(session, authorization, request_id)
        storage = get_storage()
        if not isinstance(storage, SupabaseStorage):
            raise error(409, "Upload the video to this server instead.")
        path = _video_path(ticket.id)
        with _storage("Video not uploaded."):
            found = storage.info(path)
        if found is None:
            raise error(404, "Video not uploaded.")
        size, kind = found[0], _media_type(found[1])
        if kind not in VIDEO_TYPES or not 0 < size <= get_settings().support_video_max_bytes:
            with _storage("Video not uploaded."):
                storage.delete([path])
            raise error(400, "Video must be MP4, WebM or QuickTime and at most the size limit.")
        return self._video_added(session, ticket, kind)

    def add_video(
        self, session: Session, authorization: str | None, request_id: str, content_type: str | None, data: bytes
    ) -> dict:
        ticket = self._active_owned(session, authorization, request_id)
        kind = _media_type(content_type)
        require(kind in VIDEO_TYPES, "Video must be MP4, WebM or QuickTime.")
        require(0 < len(data) <= get_settings().support_video_max_bytes, "Video is empty or too large.")
        with _storage("Support request not found or expired."):
            get_storage().put(_video_path(ticket.id), data, kind)
        return self._video_added(session, ticket, kind)

    def _video_added(self, session: Session, ticket: SupportRequest, kind: str) -> dict:
        ticket.video_type = kind
        session.add(ticket)
        session.commit()
        self._media_changed(session, ticket)
        return {"hasVideo": True}

    def video_for(self, session: Session, responder_id: str, request_id: str) -> dict:
        """A short-lived link to the video (Storage), or None: then fetch the bytes from `video_bytes`."""
        self.purge(session)
        ticket = self._find(session, request_id)
        self._may_view_media(session, ticket, responder_id)
        if ticket.video_type is None:
            raise error(404, "Video not found.")
        storage = get_storage()
        if isinstance(storage, SupabaseStorage):
            with _storage("Video not found."):
                return {"url": storage.signed_url(_video_path(ticket.id), VIDEO_URL_SECONDS)}
        return {"url": None}

    def video_bytes(self, session: Session, responder_id: str, request_id: str) -> tuple[str, bytes]:
        self.purge(session)
        ticket = self._find(session, request_id)
        self._may_view_media(session, ticket, responder_id)
        if ticket.video_type is None:
            raise error(404, "Video not found.")
        with _storage("Video not found."):
            return ticket.video_type, get_storage().get(_video_path(ticket.id))


support = SupportService()
