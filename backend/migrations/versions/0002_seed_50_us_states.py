"""Seed all 50 US states across 4 Census regions for geographic diversity tracking.

Revision ID: 0002_seed_50_us_states
Revises: 0001_initial_schema
Create Date: 2026-12-29
"""

from alembic import op
import sqlalchemy as sa

revision = "0002_seed_50_us_states"
down_revision = "0001_initial_schema"
branch_labels = None
depends_on = None

US_STATES_SEED = [
    # Northeast (9)
    ("ME", "Maine", "NORTHEAST"),
    ("VT", "Vermont", "NORTHEAST"),
    ("NH", "New Hampshire", "NORTHEAST"),
    ("MA", "Massachusetts", "NORTHEAST"),
    ("RI", "Rhode Island", "NORTHEAST"),
    ("CT", "Connecticut", "NORTHEAST"),
    ("NY", "New York", "NORTHEAST"),
    ("NJ", "New Jersey", "NORTHEAST"),
    ("PA", "Pennsylvania", "NORTHEAST"),
    # Midwest (12)
    ("OH", "Ohio", "MIDWEST"),
    ("MI", "Michigan", "MIDWEST"),
    ("IN", "Indiana", "MIDWEST"),
    ("IL", "Illinois", "MIDWEST"),
    ("WI", "Wisconsin", "MIDWEST"),
    ("MN", "Minnesota", "MIDWEST"),
    ("IA", "Iowa", "MIDWEST"),
    ("MO", "Missouri", "MIDWEST"),
    ("ND", "North Dakota", "MIDWEST"),
    ("SD", "South Dakota", "MIDWEST"),
    ("NE", "Nebraska", "MIDWEST"),
    ("KS", "Kansas", "MIDWEST"),
    # South (16)
    ("DE", "Delaware", "SOUTH"),
    ("MD", "Maryland", "SOUTH"),
    ("VA", "Virginia", "SOUTH"),
    ("WV", "West Virginia", "SOUTH"),
    ("NC", "North Carolina", "SOUTH"),
    ("SC", "South Carolina", "SOUTH"),
    ("GA", "Georgia", "SOUTH"),
    ("FL", "Florida", "SOUTH"),
    ("KY", "Kentucky", "SOUTH"),
    ("TN", "Tennessee", "SOUTH"),
    ("AL", "Alabama", "SOUTH"),
    ("MS", "Mississippi", "SOUTH"),
    ("AR", "Arkansas", "SOUTH"),
    ("LA", "Louisiana", "SOUTH"),
    ("OK", "Oklahoma", "SOUTH"),
    ("TX", "Texas", "SOUTH"),
    # West (13)
    ("MT", "Montana", "WEST"),
    ("ID", "Idaho", "WEST"),
    ("WY", "Wyoming", "WEST"),
    ("CO", "Colorado", "WEST"),
    ("NM", "New Mexico", "WEST"),
    ("AZ", "Arizona", "WEST"),
    ("UT", "Utah", "WEST"),
    ("NV", "Nevada", "WEST"),
    ("WA", "Washington", "WEST"),
    ("OR", "Oregon", "WEST"),
    ("CA", "California", "WEST"),
    ("AK", "Alaska", "WEST"),
    ("HI", "Hawaii", "WEST"),
]


def upgrade() -> None:
    us_states_table = sa.table(
        "us_states",
        sa.column("code", sa.String(2)),
        sa.column("name", sa.String(60)),
        sa.column("census_region", sa.String(20)),
    )
    op.bulk_insert(
        us_states_table,
        [{"code": code, "name": name, "census_region": region} for code, name, region in US_STATES_SEED],
    )


def downgrade() -> None:
    op.execute("DELETE FROM us_states")
