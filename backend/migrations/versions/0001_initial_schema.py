"""Initial normalized Raily provenance & editorial schema.

Revision ID: 0001_initial_schema
Revises: None
Create Date: 2026-12-29
"""

from alembic import op
import sqlalchemy as sa

revision = "0001_initial_schema"
down_revision = None
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "sources",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("name", sa.String(200), nullable=False),
        sa.Column("category", sa.String(40), nullable=False),
        sa.Column("country_code", sa.String(10), nullable=False),
        sa.Column("base_url", sa.String(500), nullable=False),
        sa.Column("reliability_notes", sa.Text(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now()),
    )

    op.create_table(
        "institutions",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("name", sa.String(200), nullable=False),
        sa.Column("official_name", sa.String(240), nullable=False),
        sa.Column("country_code", sa.String(10), nullable=False),
        sa.Column("branch", sa.String(40), nullable=False),
        sa.Column("parent_id", sa.String(64), sa.ForeignKey("institutions.id"), nullable=True),
    )

    op.create_table(
        "documents",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("source_id", sa.String(64), sa.ForeignKey("sources.id"), nullable=False),
        sa.Column("url", sa.String(1000), nullable=False, unique=True),
        sa.Column("canonical_title", sa.String(500), nullable=False),
        sa.Column("original_language", sa.String(20), nullable=False, server_default="en"),
        sa.Column("doc_type", sa.String(60), nullable=False),
        sa.Column("published_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("retrieved_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("content_hash_sha256", sa.String(64), nullable=False, index=True),
        sa.Column("raw_excerpt", sa.Text(), nullable=True),
        sa.Column("revision_number", sa.Integer(), nullable=False, server_default="1"),
    )

    op.create_table(
        "events",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("canonical_slug", sa.String(160), nullable=False, unique=True),
        sa.Column("pillar", sa.String(60), nullable=False),
        sa.Column("status_fingerprint", sa.String(64), nullable=False),
        sa.Column("first_published_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("last_material_change_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("latest_retrieved_at", sa.DateTime(timezone=True), nullable=False),
    )

    op.create_table(
        "us_states",
        sa.Column("code", sa.String(2), primary_key=True),
        sa.Column("name", sa.String(60), nullable=False),
        sa.Column("census_region", sa.String(20), nullable=False),
    )

    op.create_table(
        "editions",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("edition_date", sa.Date(), nullable=False),
        sa.Column("cycle_wib", sa.String(16), nullable=False),
        sa.Column("orientation_id", sa.Text(), nullable=False),
        sa.Column("orientation_en", sa.Text(), nullable=False),
        sa.Column("estimated_read_minutes", sa.Integer(), nullable=False),
        sa.Column("unchanged_suppressed_count", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("published_at", sa.DateTime(timezone=True), nullable=False),
    )

    op.create_table(
        "articles",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("edition_id", sa.String(64), sa.ForeignKey("editions.id"), nullable=False),
        sa.Column("event_id", sa.String(64), sa.ForeignKey("events.id"), nullable=True),
        sa.Column("environment", sa.String(20), nullable=False),
        sa.Column("cadence", sa.String(20), nullable=False),
        sa.Column("pillar_id", sa.String(120), nullable=False),
        sa.Column("pillar_en", sa.String(120), nullable=False),
        sa.Column("institution_badge", sa.String(200), nullable=False),
        sa.Column("headline_id", sa.String(360), nullable=False),
        sa.Column("headline_en", sa.String(360), nullable=False),
        sa.Column("subheadline_id", sa.Text(), nullable=False),
        sa.Column("subheadline_en", sa.Text(), nullable=False),
        sa.Column("body_markdown_id", sa.Text(), nullable=False),
        sa.Column("body_markdown_en", sa.Text(), nullable=False),
        sa.Column("what_to_watch_next_id", sa.Text(), nullable=False),
        sa.Column("what_to_watch_next_en", sa.Text(), nullable=False),
        sa.Column("read_minutes", sa.Integer(), nullable=False),
        sa.Column("qa_status", sa.String(20), nullable=False, server_default="PENDING"),
        sa.Column("is_demonstration", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("us_state_code", sa.String(2), sa.ForeignKey("us_states.code"), nullable=True),
    )

    op.create_table(
        "legislative_records",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("article_id", sa.String(64), sa.ForeignKey("articles.id"), nullable=True),
        sa.Column("bill_number", sa.String(40), nullable=False),
        sa.Column("congress_session", sa.String(40), nullable=False),
        sa.Column("chamber", sa.String(40), nullable=False),
        sa.Column("committee", sa.String(160), nullable=False),
        sa.Column("stage", sa.String(60), nullable=False),
        sa.Column("is_enacted_law", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("cbo_summary_id", sa.Text(), nullable=True),
        sa.Column("last_action_date", sa.Date(), nullable=True),
    )

    op.create_table(
        "executive_actions",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("article_id", sa.String(64), sa.ForeignKey("articles.id"), nullable=True),
        sa.Column("action_type", sa.String(60), nullable=False),
        sa.Column("agency", sa.String(160), nullable=False),
        sa.Column("legal_authority", sa.String(240), nullable=False),
        sa.Column("federal_register_doc_num", sa.String(60), nullable=True),
        sa.Column("implementation_status", sa.String(60), nullable=False),
        sa.Column("court_challenge_status", sa.Text(), nullable=True),
    )

    op.create_table(
        "evidences",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("article_id", sa.String(64), sa.ForeignKey("articles.id"), nullable=False),
        sa.Column("document_id", sa.String(64), sa.ForeignKey("documents.id"), nullable=True),
        sa.Column("epistemic_class", sa.String(32), nullable=False),
        sa.Column("statement_id", sa.Text(), nullable=False),
        sa.Column("statement_en", sa.Text(), nullable=False),
        sa.Column("source_ref", sa.String(240), nullable=False),
    )

    op.create_table(
        "citations",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("article_id", sa.String(64), sa.ForeignKey("articles.id"), nullable=False),
        sa.Column("title", sa.String(300), nullable=False),
        sa.Column("publisher", sa.String(160), nullable=False),
        sa.Column("url", sa.String(1000), nullable=False),
        sa.Column("source_category", sa.String(40), nullable=False),
        sa.Column("is_alternative_reading", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("perspective_id", sa.Text(), nullable=False),
        sa.Column("perspective_en", sa.Text(), nullable=False),
    )

    op.create_table(
        "state_coverage",
        sa.Column("id", sa.Integer(), primary_key=True, autoincrement=True),
        sa.Column("state_code", sa.String(2), sa.ForeignKey("us_states.code"), nullable=False),
        sa.Column("edition_id", sa.String(64), sa.ForeignKey("editions.id"), nullable=False),
        sa.Column("article_id", sa.String(64), sa.ForeignKey("articles.id"), nullable=False),
        sa.Column("policy_domain", sa.String(80), nullable=False),
        sa.Column("published_at", sa.DateTime(timezone=True), nullable=False),
    )


def downgrade() -> None:
    for table in [
        "state_coverage",
        "citations",
        "evidences",
        "executive_actions",
        "legislative_records",
        "articles",
        "editions",
        "us_states",
        "events",
        "documents",
        "institutions",
        "sources",
    ]:
        op.drop_table(table)
