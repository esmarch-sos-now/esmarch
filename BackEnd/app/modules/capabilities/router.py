from fastapi import APIRouter, Depends
from sqlmodel import Session

from app.core.config import get_settings
from app.core.db import get_session
from app.modules.aeds.service import operational
from app.modules.facilities import catalog as facility_catalog
from app.modules.guides.schemas import Audience
from app.modules.guides.service import catalog as guides
from app.modules.support.service import PRESENCE_TTL, REQUEST_TTL

router = APIRouter(prefix="/api", tags=["capabilities"])


@router.get("/capabilities")
def capabilities(session: Session = Depends(get_session)) -> dict:
    s = get_settings()
    g = guides.all("vi", Audience.ADULT, True)
    return {
        "project": "Esmarch",
        "apiVersion": "0.2.0",
        "emergencyNumber": "115",
        "phase1": {
            "facilities": {"apiReady": True, "verifiedCount": len(facility_catalog.all_facilities(session))},
            "featuredScenarioIds": ["cardiac", "choking", "stroke"],
            "guides": [
                {"scenarioId": x.scenario_id, "status": x.status, "formats": [f.value for f in x.available_formats]}
                for x in g
            ],
        },
        "phase2": {
            "locales": [lang.model_dump(by_alias=True) for lang in guides.languages()],
            "audiences": [a.value for a in Audience],
            "watchDelivery": "CLIENT_COMPANION",
            "videoAnswers": "REVIEWED_CONTENT_LOOKUP",
            "aeds": {"apiReady": True, "verifiedOperationalCount": len(operational(session))},
        },
        "phase3": {
            "apiReady": True,
            "adminConfigured": s.admin_configured,
            # The same values POST /api/support-requests reports and uses.
            "delivery": "RESPONDER_PUSH" if s.realtime_configured else "RESPONDER_POLLING",
            "presenceTtlSeconds": int(PRESENCE_TTL.total_seconds()),
            "requestTtlSeconds": int(REQUEST_TTL.total_seconds()),
            "storage": "POSTGRES",  # presence, requests and invitations; shared by every instance
            "mediaStorage": "SUPABASE_STORAGE" if s.realtime_configured else "PROCESS_MEMORY",
            "dispatchConnected": False,
        },
    }
