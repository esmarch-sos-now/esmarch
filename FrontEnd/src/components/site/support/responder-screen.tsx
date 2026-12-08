"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import { Bike, BookOpenCheck, Car, CheckCircle2, HandHeart, ImageIcon, ImageOff, Loader2, MapPin, PartyPopper, Phone, Power, Volume2, X } from "lucide-react";
import { CompletedCourseChips } from "@/components/site/courses/completed-courses";
import AppNav from "@/components/site/app-nav";
import { Page } from "@/components/site/primitives";
import IncomingCallOverlay from "@/components/site/support/incoming-call-overlay";
import { previewScenePhotos } from "@/components/site/support/incoming-call-preview-photos";
import PointMap from "@/components/site/support/point-map";
import SupporterOnboarding, { SupporterIntroSignedOut } from "@/components/site/support/supporter-onboarding";
import { scenePhotoPaths, useAuthedObjectUrls, useSceneVideo, type SceneMedia } from "@/components/site/support/use-scene-media";
import { Button } from "@/components/ui/button";
import { courseCopy, onboardingCopy, supportCopy } from "@/content/app";
import { responderMessages } from "@/content/support-messages";
import { formatDistance, formatPhone } from "@/content/facilities";
import { useAuthFetch, useSession } from "@/hooks/use-auth";
import { useSupporterProfile } from "@/hooks/use-supporter";
import { DEMO_LOCATION_ENABLED, useLivePosition } from "@/hooks/useLivePosition";
import { useSupportChannel, type ChannelStatus } from "@/hooks/useSupportChannel";
import { formatDuration, useDirections, type Vehicle } from "@/lib/directions";
import { notifyInBackground, ring, unlockAlarm } from "@/lib/support/alarm";
import { DEMO_SUPPORTER_OFFSET_METERS, offsetNorth } from "@/lib/support/demo-offset";
import { distanceBeforeAccepting, type ResponderRequest } from "@/lib/support/protocol";
import { COURSES_PATH } from "@/lib/auth/paths";
import { cn } from "@/lib/utils";

const LOGIN_NEXT = "/dang-nhap?next=%2Fapp%2Fsan-sang-ho-tro";
const KEEPALIVE_MS = 60_000; // presence lives 5 min on the server

const RING_EVERY_MS = 4000; // the bell repeats until the request is accepted, declined or gone

const rounded = (value: number | undefined, digits: number) => (value === undefined ? "" : value.toFixed(digits));

const JSON_HEADERS = { "Content-Type": "application/json" };
const NO_PATHS: readonly string[] = [];
const PREVIEW_PHOTOS: SceneMedia[] = previewScenePhotos.map((url) => ({ status: "ready", url }));

/** The backend's Problem Details `detail` (English, for matching only; never shown). */
const readDetail = (response: Response) =>
  response.json().then(
    (body: { detail?: unknown }) => (typeof body?.detail === "string" ? body.detail : ""),
    () => "",
  );

// Người hỗ trợ (đã xác minh): bật "Sẵn sàng" mà không cần GPS. Yêu cầu tới qua Supabase Realtime như một cuộc gọi đến
// (chuông, màn hình toàn trang với khu vực, mô tả, ảnh, video). GPS chỉ bắt đầu sau khi nhận yêu cầu; phiên hỗ trợ
// hiển thị vị trí chính xác, số điện thoại, ảnh, video và dẫn đường; xong bấm Hoàn thành.
export default function ResponderScreen() {
  const c = supportCopy.responder;
  const m = responderMessages;
  const { user, status: sessionStatus } = useSession();
  const authFetch = useAuthFetch();
  const profile = useSupporterProfile();
  // Only a verified supporter gets the supporter mode; everyone else sees the way there (SupporterOnboarding).
  const enrolled = profile.data?.status === "verified";

  const [wantAvailable, setWantAvailable] = useState(false);
  const [available, setAvailable] = useState(false);
  const [offers, setOffers] = useState<ResponderRequest[]>([]);
  const [active, setActive] = useState<ResponderRequest | null>(null);
  const [notice, setNotice] = useState("");

  // Approved since the last visit: say "Đăng ký thành công" for this visit, and tell the server it was seen so it is
  // not said again (on any device).
  const [welcome, setWelcome] = useState(false);
  const welcomed = useRef(false);
  const justVerified = profile.data?.justVerified === true;
  useEffect(() => {
    if (!justVerified || welcomed.current) return;
    welcomed.current = true;
    queueMicrotask(() => setWelcome(true));
    authFetch("/api/support/me/welcome", { method: "POST" }).catch(() => undefined);
  }, [justVerified, authFetch]);
  // GPS runs while ready (requests go to the nearest supporters first, and show them the distance) and while helping
  // (it moves us on the requester's map). Switching "Sẵn sàng" on is the consent; off stops it and the server drops it.
  const { position: gpsPosition, status: positionStatus } = useLivePosition(wantAvailable || active !== null, false);
  // Demo (requester and supporter on one computer): stand 1 km north of the GPS reading, or of the requester when this
  // browser has no fix, so the map always has a route to show.
  const requesterLat = active?.latitude;
  const requesterLng = active?.longitude;
  const position = useMemo(() => {
    if (!DEMO_LOCATION_ENABLED) return gpsPosition;
    const requester = requesterLat != null && requesterLng != null ? { lat: requesterLat, lng: requesterLng } : null;
    return offsetNorth(gpsPosition ?? requester, DEMO_SUPPORTER_OFFSET_METERS);
  }, [gpsPosition, requesterLat, requesterLng]);

  // Readiness survives a reload: start from what the server says.
  const readinessLoaded = useRef(false);
  useEffect(() => {
    if (profile.data?.status === "verified" && !readinessLoaded.current) {
      readinessLoaded.current = true;
      if (profile.data.available) queueMicrotask(() => setWantAvailable(true));
    }
  }, [profile.data]);

  const removeOffer = (id: string) => setOffers((current) => current.filter((offer) => offer.id !== id));
  const showList = useCallback((requests: ResponderRequest[]) => {
    setActive(requests.find((r) => r.status === "ACCEPTED") ?? null);
    setOffers(requests.filter((r) => r.status === "OPEN"));
  }, []);

  // Requests come over HTTP; a Supabase Realtime signal (or a timer) only says "fetch again".
  const seen = useRef(new Set<string>());
  const refresh = useCallback(async () => {
    const response = await authFetch("/api/support/me/requests");
    if (!response.ok) return;
    const requests = (await response.json()) as ResponderRequest[];
    for (const request of requests) {
      if (request.status === "OPEN" && !seen.current.has(request.id)) {
        const distance = distanceBeforeAccepting(request);
        notifyInBackground(c.alertTitle, distance ? `${request.situation ?? c.someone} · ${distance}` : (request.situation ?? c.someone));
      }
    }
    seen.current = new Set(requests.map((request) => request.id));
    showList(requests);
  }, [authFetch, showList, c.alertTitle, c.someone]);

  const { status: socketStatus } = useSupportChannel({
    enabled: enrolled,
    topic: user ? `support:responder:${user.id}` : null,
    refresh,
    onSignal: (type) => {
      if (type === "request.taken") setNotice(c.taken);
      else if (type === "request.cancelled") setNotice(c.cancelled);
      else if (type === "request.expired") setNotice(c.expired);
    },
  });

  // Tell the server: `available` while waiting (with the position when we have one; also refreshes presence),
  // `location` while helping (moves us on the requester's map), `unavailable` when switched off. While waiting the
  // position is rounded to ~100 m, so GPS jitter does not send an update every few seconds.
  const activeId = active?.id;
  const lat = rounded(position?.lat, activeId ? 4 : 3);
  const lng = rounded(position?.lng, activeId ? 4 : 3);
  const [tick, setTick] = useState(0);
  useEffect(() => {
    if (!wantAvailable && !activeId) return;
    const timer = setInterval(() => setTick((value) => value + 1), KEEPALIVE_MS);
    return () => clearInterval(timer);
  }, [wantAvailable, activeId]);

  // A failed switch rolls `wantAvailable` back; `skipNextSend` keeps that rollback from being sent to the server
  // (it only restores what the server already has). Only the newest availability call decides the state (`sendSeq`).
  // `confirmed`: the server took "available" since it was switched on, so a later failed keep-alive retries on the next
  // tick instead of switching readiness off.
  const lastSent = useRef("");
  const sendSeq = useRef(0);
  const skipNextSend = useRef(false);
  const confirmed = useRef(false);
  useEffect(() => {
    if (!enrolled) return;
    if (skipNextSend.current) {
      skipNextSend.current = false;
      lastSent.current = wantAvailable ? "available" : activeId ? "location" : "off";
      return;
    }
    const point = lat && lng ? { latitude: Number(lat), longitude: Number(lng) } : null;
    const putAvailability = (body: object) =>
      authFetch("/api/support/me/availability", { method: "PUT", headers: JSON_HEADERS, body: JSON.stringify(body) }).then(
        (response) => response.ok,
        () => false,
      );
    if (activeId && point) {
      // Best effort: the next GPS step or keep-alive sends it again.
      authFetch("/api/support/me/location", { method: "POST", headers: JSON_HEADERS, body: JSON.stringify(point) }).catch(() => undefined);
    } else if (wantAvailable) {
      const seq = ++sendSeq.current;
      void putAvailability(point ? { available: true, ...point, consentToLocationUse: true } : { available: true }).then((ok) => {
        if (seq !== sendSeq.current) return;
        if (ok) {
          confirmed.current = true;
          setAvailable(true);
        } else if (confirmed.current) {
          setAvailable(false);
          setNotice(m.availabilityLost);
        } else {
          skipNextSend.current = true;
          setWantAvailable(false);
          setNotice(m.availabilityOnFailed);
        }
      });
    } else if (lastSent.current === "available") {
      const seq = ++sendSeq.current;
      void putAvailability({ available: false }).then((ok) => {
        if (seq !== sendSeq.current) return;
        if (ok) {
          setAvailable(false);
        } else {
          // The server still has us as ready: say so instead of showing "off".
          skipNextSend.current = true;
          setWantAvailable(true);
          setNotice(m.availabilityOffFailed);
        }
      });
    }
    lastSent.current = wantAvailable ? "available" : activeId ? "location" : "off";
  }, [enrolled, wantAvailable, activeId, lat, lng, tick, authFetch, m]);

  const toggle = async () => {
    // Must run synchronously inside the tap: phones only let a page play sound after a user gesture
    if (!wantAvailable) {
      unlockAlarm();
      confirmed.current = false;
    }
    setWantAvailable((value) => !value);
    setNotice("");
    if (!wantAvailable && "Notification" in window && Notification.permission === "default") {
      await Notification.requestPermission().catch(() => undefined);
    }
  };

  // The bell rings right away for a new request and repeats every few seconds until it is accepted, declined or gone
  const ringing = offers.length > 0 && active === null;
  const newest = offers[0]?.id;
  useEffect(() => {
    if (!ringing) return;
    ring();
    const timer = setInterval(ring, RING_EVERY_MS);
    return () => clearInterval(timer);
  }, [ringing, newest]);

  // One accept at a time: a double tap (or the list and the overlay together) must not send two.
  const [accepting, setAccepting] = useState<string | null>(null);
  const acceptBusy = useRef(false);
  const accept = async (offer: ResponderRequest) => {
    if (acceptBusy.current) return;
    acceptBusy.current = true;
    setAccepting(offer.id);
    setNotice("");
    try {
      const response = await authFetch(`/api/support/me/requests/${offer.id}/accept`, { method: "POST" });
      if (response.ok) {
        removeOffer(offer.id);
        setActive((await response.json()) as ResponderRequest);
        return;
      }
      const detail = await readDetail(response);
      if (response.status === 409 && /eligible/i.test(detail)) {
        // Readiness lapsed (or the request needs another skill): the offer stays, so it can be taken after "Sẵn sàng".
        setNotice(m.acceptNotEligible);
      } else if (response.status === 409) {
        removeOffer(offer.id);
        setNotice(c.taken);
      } else if (response.status === 404) {
        removeOffer(offer.id);
        setNotice(c.expired);
      } else if (response.status === 403) {
        removeOffer(offer.id);
        setNotice(m.acceptNotInvited);
      } else {
        setNotice(m.acceptFailed);
      }
    } catch {
      setNotice(m.acceptFailed);
    } finally {
      acceptBusy.current = false;
      setAccepting(null);
    }
  };

  const decline = (offer: ResponderRequest) => {
    removeOffer(offer.id);
    authFetch(`/api/support/me/requests/${offer.id}/decline`, { method: "POST" }).catch(() => undefined);
  };

  const [completing, setCompleting] = useState(false);
  const completeBusy = useRef(false);
  const complete = async () => {
    if (!active || completeBusy.current) return;
    completeBusy.current = true;
    setCompleting(true);
    setNotice("");
    try {
      const response = await authFetch(`/api/support/me/requests/${active.id}/complete`, { method: "POST" });
      if (response.ok) {
        setActive(null);
        setNotice(c.completed);
      } else if (response.status === 403 || response.status === 404 || response.status === 409) {
        // No longer ours to complete (cancelled, expired or already done): let the server's list decide what to show.
        setNotice(m.completeGone);
        await refresh().catch(() => undefined);
      } else {
        setNotice(m.completeFailed);
      }
    } catch {
      setNotice(m.completeFailed);
    } finally {
      completeBusy.current = false;
      setCompleting(false);
    }
  };

  // The ringing offer's photos and video, fetched with the account's token (see use-scene-media).
  const ringingOffer = ringing ? offers[0] : null;
  const ringingPhotos = useAuthedObjectUrls(ringingOffer ? scenePhotoPaths(ringingOffer.id, ringingOffer.photoCount) : NO_PATHS);
  const ringingVideo = useSceneVideo(ringingOffer?.hasVideo ? ringingOffer.id : null);

  // Design preview of the incoming-call screen: /app/san-sang-ho-tro?preview=call (no real request is involved).
  // Development only: in production anyone could open a fake emergency call with this link.
  const [previewOffer, setPreviewOffer] = useState<ResponderRequest | null>(null);
  useEffect(() => {
    if (process.env.NODE_ENV === "production") return;
    if (new URLSearchParams(window.location.search).get("preview") !== "call") return;
    queueMicrotask(() =>
      setPreviewOffer({
        id: "preview",
        status: "OPEN",
        situation: "Bất tỉnh",
        description: "Người lớn tuổi ngã trước cửa hàng, không trả lời khi gọi, đang thở yếu. Cần người biết hồi sức tim phổi.",
        expiresAt: new Date(Date.now() + 2 * 60_000).toISOString(),
        photoCount: 2,
        approximateDistanceMeters: 1200,
      }),
    );
  }, []);
  const closePreview = () => {
    setPreviewOffer(null);
    setNotice(c.previewClosed);
  };

  return (
    <Page>
      <AppNav />
      <main className="mx-auto w-full max-w-180 px-4 pt-7 pb-12">
        <h1 className="text-[clamp(26px,3.4vw,36px)] leading-[1.15] font-black text-ink">{enrolled ? c.title : onboardingCopy.title}</h1>

        {sessionStatus === "unauthenticated" && <SupporterIntroSignedOut loginHref={LOGIN_NEXT} />}

        {enrolled && welcome && (
          <section className="mt-6 flex items-start gap-3 rounded-2xl border-2 border-[#1e9e4a] bg-[#f1fbf4] p-5" role="status">
            <PartyPopper aria-hidden="true" className="mt-0.5 size-6 shrink-0 text-[#1e7d3a]" />
            <div className="min-w-0 flex-1">
              <h2 className="text-lg font-black text-[#145c2a]">{c.welcomeTitle}</h2>
              <p className="mt-1 text-[15px] leading-[1.55] text-ink">{c.welcomeBody}</p>
            </div>
            <button type="button" onClick={() => setWelcome(false)} aria-label={c.dismiss} className="cursor-pointer text-muted-foreground"><X className="size-4" /></button>
          </section>
        )}

        {user && profile.isLoading && <p className="mt-6 text-sm text-muted-foreground">{c.loading}</p>}

        {user && profile.error && (
          <section className="mt-6">
            <p className="text-[15px] text-ink">{c.loadFailed}</p>
            <Button variant="outline" onClick={() => void profile.mutate()} className="mt-4 rounded-full">{c.retry}</Button>
          </section>
        )}

        {user && profile.data && !enrolled && (
          <SupporterOnboarding
            profile={profile.data}
            defaultName={user.displayName ?? ""}
            onChanged={(next) => void profile.mutate(next, { revalidate: false })}
          />
        )}

        {enrolled && (
          <>
            <section className="mt-6">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <p className="text-sm text-muted-foreground">{profile.data?.displayName} · {formatPhone(profile.data?.contactPhone ?? "")}</p>
                  <p className={cn("mt-1 text-lg font-bold", available ? "text-[#1e7d3a]" : "text-ink")}>{available ? c.on : wantAvailable ? c.turningOn : c.off}</p>
                </div>
                <Button onClick={toggle} variant={wantAvailable ? "outline" : "default"} className="h-11 rounded-full px-5 font-bold [&_svg]:size-4.5">
                  <Power aria-hidden="true" /> {wantAvailable ? c.turnOff : c.turnOn}
                </Button>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <ConnectionChip status={socketStatus} />
                <Link
                  href={COURSES_PATH}
                  className="mt-3 inline-flex items-center gap-1.5 rounded-full border border-line bg-white px-2.5 py-1 text-xs font-semibold text-ink hover:border-brand hover:text-brand [&_svg]:size-3.5"
                >
                  <BookOpenCheck aria-hidden="true" /> {c.courseLink}
                </Link>
                <button
                  type="button"
                  onClick={() => { unlockAlarm(); ring(); }}
                  className="mt-3 inline-flex cursor-pointer items-center gap-1.5 rounded-full border border-line bg-white px-2.5 py-1 text-xs font-semibold text-ink hover:border-brand hover:text-brand [&_svg]:size-3.5"
                >
                  <Volume2 aria-hidden="true" /> {c.testSound}
                </button>
              </div>
              <CompletedCourseChips courses={profile.data?.completedCourses ?? []} label={courseCopy.earned} className="mt-2.5" />
              <p className="mt-3 text-sm leading-snug text-muted-foreground">{c.locationPrivacy}</p>
              {active && positionStatus === "denied" && <p className="mt-2 text-sm text-brand">{c.locationDenied}</p>}
              {!active && wantAvailable && positionStatus === "denied" && <p className="mt-2 text-sm text-brand">{c.locationDeniedWaiting}</p>}
            </section>

            {notice && (
              <p className="mt-4 flex items-center justify-between gap-2 rounded-xl bg-[#f4f4f5] px-4 py-2.5 text-sm text-ink" role="status">
                {notice}
                <button type="button" onClick={() => setNotice("")} aria-label={c.dismiss} className="cursor-pointer text-muted-foreground"><X className="size-4" /></button>
              </p>
            )}

            {active ? (
              <ActiveRequest key={active.id} request={active} me={position} completing={completing} onComplete={() => void complete()} />
            ) : (
              <section className="mt-6" aria-live="assertive">
                <h2 className="text-lg font-bold text-ink">{c.incoming}</h2>
                {offers.length === 0 ? (
                  <p className="mt-2 text-sm text-muted-foreground">{available ? c.waiting : c.offHint}</p>
                ) : (
                  <ul className="mt-3 grid gap-3">
                    {offers.map((offer) => (
                      <li key={offer.id} className="animate-step-rise rounded-2xl border-2 border-brand bg-white p-4.5 shadow-[0_10px_30px_rgba(218,54,26,.15)]">
                        <p className="text-xs font-bold tracking-wide text-brand uppercase">{c.alertTitle}</p>
                        <h3 className="mt-1 text-xl font-black text-ink">{offer.situation ?? c.someone}</h3>
                        <p className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-muted-foreground">
                          <span className="inline-flex items-center gap-1"><MapPin className="size-3.5" /> {distanceBeforeAccepting(offer) ?? c.placeAfterAccepting}</span>
                          {offer.photoCount > 0 && <span className="inline-flex items-center gap-1"><ImageIcon className="size-3.5" /> {c.photoCount(offer.photoCount)}</span>}
                        </p>
                        {offer.description && <p className="mt-2 text-[15px] leading-snug text-ink">{offer.description}</p>}
                        <div className="mt-3.5 grid grid-cols-2 gap-2.5">
                          <Button variant="outline" onClick={() => decline(offer)} className="h-11 rounded-full">{c.decline}</Button>
                          <Button onClick={() => void accept(offer)} disabled={accepting !== null} className="h-11 rounded-full font-bold [&_svg]:size-4.5">
                            {accepting === offer.id ? <Loader2 aria-hidden="true" className="animate-spin" /> : <HandHeart aria-hidden="true" />}{" "}
                            {accepting === offer.id ? m.accepting : c.accept}
                          </Button>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </section>
            )}
          </>
        )}
      </main>
      {previewOffer ? (
        <IncomingCallOverlay offer={previewOffer} photos={PREVIEW_PHOTOS} onAccept={closePreview} onDecline={closePreview} />
      ) : (
        ringingOffer && (
          <IncomingCallOverlay
            offer={ringingOffer}
            photos={ringingPhotos}
            video={ringingVideo?.status === "ready" ? ringingVideo.url : undefined}
            others={offers.length - 1}
            error={notice}
            accepting={accepting === ringingOffer.id}
            onAccept={() => void accept(ringingOffer)}
            onDecline={() => decline(ringingOffer)}
          />
        )
      )}
    </Page>
  );
}

function ConnectionChip({ status }: { status: ChannelStatus }) {
  const c = supportCopy.responder.connection;
  const [label, dot] =
    status === "open" ? [c.open, "bg-[#1e9e4a]"] : status === "polling" ? [c.polling, "bg-[#9aa0a6]"] : [c.connecting, "bg-[#e3a008]"];
  return (
    <p className="mt-3 inline-flex items-center gap-1.5 rounded-full bg-[#f4f4f5] px-2.5 py-1 text-xs text-muted-foreground">
      <span className={cn("size-2 rounded-full", dot)} aria-hidden="true" /> {label}
    </p>
  );
}

const vehicles: { id: Vehicle; label: string; icon: typeof Car }[] = [
  { id: "motorbike", label: "Xe máy", icon: Bike },
  { id: "car", label: "Ô tô", icon: Car },
];

function ActiveRequest({
  request,
  me,
  completing,
  onComplete,
}: {
  request: ResponderRequest;
  me: { lat: number; lng: number } | null;
  completing: boolean;
  onComplete: () => void;
}) {
  const c = supportCopy.responder;
  const m = responderMessages;
  const [vehicle, setVehicle] = useState<Vehicle>("motorbike");
  const [activeRoute, setActiveRoute] = useState(0);
  const target = request.latitude != null && request.longitude != null ? { lat: request.latitude, lng: request.longitude } : null;
  // Route from the first position we have once the request is accepted (there may be no GPS fix yet at that moment);
  // re-routing on every GPS step would spend Mapbox calls. Latched during render, React's "adjust state on change".
  const [origin, setOrigin] = useState(me);
  if (origin === null && me !== null) setOrigin(me);
  const directions = useDirections(origin, target, vehicle);
  const routes = directions.data ?? [];
  const route = routes[Math.min(activeRoute, Math.max(0, routes.length - 1))];
  const photos = useAuthedObjectUrls(scenePhotoPaths(request.id, request.photoCount));
  const video = useSceneVideo(request.hasVideo ? request.id : null);
  return (
    <section className="mt-6 grid gap-4" aria-live="polite">
      <div className="rounded-2xl border-2 border-[#1a73e8] bg-white p-4.5">
        <p className="text-xs font-bold tracking-wide text-[#1a73e8] uppercase">{c.helping}</p>
        <h2 className="mt-1 text-2xl font-black text-ink">{request.situation ?? c.someone}</h2>
        {request.description && <p className="mt-1.5 text-[15px] leading-snug text-ink">{request.description}</p>}
        <div className="mt-3.5 flex flex-wrap gap-2.5">
          {request.contactPhone && (
            <Button asChild className="rounded-full font-bold [&_svg]:size-4">
              <a href={`tel:${request.contactPhone}`}><Phone aria-hidden="true" /> {c.call} {formatPhone(request.contactPhone)}</a>
            </Button>
          )}
          <Button variant="outline" onClick={onComplete} disabled={completing} className="rounded-full font-semibold [&_svg]:size-4">
            {completing ? <Loader2 aria-hidden="true" className="animate-spin" /> : <CheckCircle2 aria-hidden="true" />} {completing ? m.completing : c.complete}
          </Button>
        </div>
        {photos.length > 0 && (
          <div className="mt-4 flex flex-wrap gap-2.5">
            {photos.map((photo, index) =>
              photo.status === "ready" ? (
                <a key={index} href={photo.url} target="_blank" rel="noreferrer" className="block size-24 overflow-hidden rounded-xl border border-line">
                  <img src={photo.url} alt={`${c.photo} ${index + 1}`} className="size-full object-cover" />
                </a>
              ) : (
                <span
                  key={index}
                  role="status"
                  className="grid size-24 place-items-center gap-1 rounded-xl border border-line bg-[#f4f4f5] p-1 text-center text-[11px] leading-tight text-muted-foreground"
                >
                  {photo.status === "loading" ? (
                    <Loader2 aria-label={m.photoLoading} className="size-5 animate-spin motion-reduce:animate-none" />
                  ) : (
                    <>
                      <ImageOff aria-hidden="true" className="size-5" /> {m.photoFailed}
                    </>
                  )}
                </span>
              ),
            )}
          </div>
        )}
        {video?.status === "ready" && <video src={video.url} controls playsInline preload="metadata" className="mt-4 max-h-64 w-full rounded-xl bg-black/5" />}
        {video?.status === "loading" && <p className="mt-4 text-sm text-muted-foreground">{m.videoLoading}</p>}
        {video?.status === "failed" && <p className="mt-4 text-sm text-muted-foreground">{m.videoFailed}</p>}
      </div>

      <div className="rounded-2xl border border-[#d2e3fc] bg-[#f6f9fe] p-3">
        <div className="inline-flex rounded-full bg-white p-0.5 shadow-[inset_0_0_0_1px_#d2e3fc]" role="group" aria-label="Phương tiện">
          {vehicles.map(({ id, label, icon: Icon }) => (
            <button
              key={id}
              type="button"
              aria-pressed={vehicle === id}
              onClick={() => { setVehicle(id); setActiveRoute(0); }}
              className="inline-flex cursor-pointer items-center gap-1.5 rounded-full px-3 py-1.5 text-[13px] font-semibold text-[#3c4043] aria-pressed:bg-[#1a73e8] aria-pressed:text-white [&_svg]:size-4"
            >
              <Icon aria-hidden="true" /> {label}
            </button>
          ))}
        </div>
        {!me && <p className="mt-2 text-sm text-muted-foreground">{c.locating}</p>}
        {directions.isLoading && <p className="mt-2 text-sm text-muted-foreground">Đang tìm đường đi…</p>}
        {directions.error && <p className="mt-2 text-sm text-[#942025]">{directions.error.message}</p>}
        {route && (
          <p className="mt-2.5 text-[15px] text-ink">
            <strong className="text-lg text-[#1a73e8]">{formatDuration(route.duration)}</strong> · {formatDistance(route.distance)}
            {routes.length > 1 && <span className="text-sm text-muted-foreground"> · {c.routesHint}</span>}
          </p>
        )}
      </div>
      <PointMap me={me} other={target} label={c.requesterPin} routes={routes} activeRoute={activeRoute} onSelectRoute={setActiveRoute} />
    </section>
  );
}
