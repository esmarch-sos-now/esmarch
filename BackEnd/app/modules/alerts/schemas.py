from datetime import datetime
from typing import Annotated

from pydantic import Field

from app.common.schemas import CamelModel


class AlertIn(CamelModel):
    scenario_id: Annotated[str, Field(min_length=1, max_length=64, pattern=r"\S")]
    latitude: Annotated[float, Field(allow_inf_nan=False, ge=-90, le=90)]
    longitude: Annotated[float, Field(allow_inf_nan=False, ge=-180, le=180)]
    note: Annotated[str | None, Field(max_length=500)] = None


class AlertOut(CamelModel):
    id: str
    scenario_id: str
    latitude: float
    longitude: float
    note: str | None
    status: str
    created_at: datetime
