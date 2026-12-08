"""row level security on every backend-only table, one photo per slot, requester IP hash

Revision ID: f2c7d9e4a6b1
Revises: e6c2a9f4b1d8
Create Date: 2026-12-08 10:00:00.000000

"""

from collections.abc import Sequence

import sqlalchemy as sa
from alembic import op

# revision identifiers, used by Alembic.
revision: str = "f2c7d9e4a6b1"
down_revision: str | Sequence[str] | None = "e6c2a9f4b1d8"
branch_labels: str | Sequence[str] | None = None
depends_on: str | Sequence[str] | None = None

# Only the backend (the table owner, which RLS does not restrict) reads these. With RLS on and no policy, Supabase's
# REST API (anon / authenticated roles) sees nothing, as for accounts and the course tables.
TABLES = (
    "verified_responders",
    "support_requests",
    "support_presence",
    "support_invites",
    "support_photos",
    "voice_calls",
    "sos_alert",
    "guides",
    "aeds",
    "facilities",
    "facility_phones",
    "alembic_version",
)


def upgrade() -> None:
    for table in TABLES:
        op.execute(f"ALTER TABLE {table} ENABLE ROW LEVEL SECURITY")
    # Concurrent uploads could share a position; keep the first photo of each slot before making slots unique.
    op.execute(
        "DELETE FROM support_photos a USING support_photos b "
        "WHERE a.request_id = b.request_id AND a.position = b.position AND a.id > b.id"
    )
    op.create_unique_constraint("uq_support_photos_request_position", "support_photos", ["request_id", "position"])
    op.add_column("support_requests", sa.Column("client_hash", sa.String(length=64), nullable=True))
    op.create_index(op.f("ix_support_requests_client_hash"), "support_requests", ["client_hash"])


def downgrade() -> None:
    op.drop_index(op.f("ix_support_requests_client_hash"), table_name="support_requests")
    op.drop_column("support_requests", "client_hash")
    op.drop_constraint("uq_support_photos_request_position", "support_photos", type_="unique")
    for table in TABLES:
        op.execute(f"ALTER TABLE {table} DISABLE ROW LEVEL SECURITY")
