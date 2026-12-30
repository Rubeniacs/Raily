"""Add V2 Personal World Intelligence Desk tables and seed 150 permanent monitoring questions.

Revision ID: 0003_v2_intelligence_desk
Revises: 0002_seed_50_us_states
Create Date: 2026-12-30
"""

from alembic import op
import sqlalchemy as sa

from app.editorial.questions_registry_150 import PERMANENT_QUESTIONS_150

revision = "0003_v2_intelligence_desk"
down_revision = "0002_seed_50_us_states"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "monitoring_questions",
        sa.Column("code", sa.String(8), primary_key=True),
        sa.Column("number", sa.Integer(), nullable=False, unique=True),
        sa.Column("category_code", sa.String(4), nullable=False),
        sa.Column("category_id", sa.String(160), nullable=False),
        sa.Column("category_en", sa.String(160), nullable=False),
        sa.Column("question_id", sa.Text(), nullable=False),
        sa.Column("question_en", sa.Text(), nullable=False),
        sa.Column("default_section", sa.String(40), nullable=False),
        sa.Column("domain_type", sa.String(32), nullable=False),
        sa.Column("last_material_change_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("last_change_hash", sa.String(64), nullable=True),
        sa.Column("last_status_summary_id", sa.Text(), nullable=True),
        sa.Column("last_status_summary_en", sa.Text(), nullable=True),
    )
    op.create_index("ix_monitoring_questions_category_code", "monitoring_questions", ["category_code"])

    op.create_table(
        "event_timeline_entries",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("event_id", sa.String(64), sa.ForeignKey("events.id"), nullable=False),
        sa.Column("question_code", sa.String(8), sa.ForeignKey("monitoring_questions.code"), nullable=True),
        sa.Column("previous_status", sa.String(120), nullable=False),
        sa.Column("current_status", sa.String(120), nullable=False),
        sa.Column("change_type", sa.String(40), nullable=False),
        sa.Column("event_date", sa.Date(), nullable=True),
        sa.Column("published_date", sa.Date(), nullable=True),
        sa.Column("source_url", sa.String(1000), nullable=False),
        sa.Column("recorded_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_event_timeline_entries_event_id", "event_timeline_entries", ["event_id"])

    op.create_table(
        "company_projects",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("company_name", sa.String(120), nullable=False),
        sa.Column("project_name", sa.String(240), nullable=False),
        sa.Column("intended_purpose_id", sa.Text(), nullable=False),
        sa.Column("intended_purpose_en", sa.Text(), nullable=False),
        sa.Column("stage", sa.String(40), nullable=False),
        sa.Column("previous_stage", sa.String(40), nullable=True),
        sa.Column("technical_novelty_id", sa.Text(), nullable=False),
        sa.Column("technical_novelty_en", sa.Text(), nullable=False),
        sa.Column("infrastructure_or_capex", sa.Text(), nullable=False),
        sa.Column("commercial_application_id", sa.Text(), nullable=False),
        sa.Column("commercial_application_en", sa.Text(), nullable=False),
        sa.Column("competitive_implications_id", sa.Text(), nullable=False),
        sa.Column("competitive_implications_en", sa.Text(), nullable=False),
        sa.Column("claim_vs_evidence_id", sa.Text(), nullable=False),
        sa.Column("claim_vs_evidence_en", sa.Text(), nullable=False),
        sa.Column("evidence_url", sa.String(1000), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_company_projects_company_name", "company_projects", ["company_name"])

    op.create_table(
        "scientific_papers",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("title", sa.String(400), nullable=False),
        sa.Column("authors", sa.String(400), nullable=False),
        sa.Column("institution_lab", sa.String(260), nullable=False),
        sa.Column("published_date", sa.Date(), nullable=True),
        sa.Column("methodology_id", sa.Text(), nullable=False),
        sa.Column("methodology_en", sa.Text(), nullable=False),
        sa.Column("evidence_summary_id", sa.Text(), nullable=False),
        sa.Column("evidence_summary_en", sa.Text(), nullable=False),
        sa.Column("is_peer_reviewed", sa.Boolean(), nullable=False, server_default=sa.text("false")),
        sa.Column("is_replicated", sa.Boolean(), nullable=False, server_default=sa.text("false")),
        sa.Column("verification_tier", sa.String(40), nullable=False),
        sa.Column("limitations_id", sa.Text(), nullable=False),
        sa.Column("limitations_en", sa.Text(), nullable=False),
        sa.Column("implications_id", sa.Text(), nullable=False),
        sa.Column("implications_en", sa.Text(), nullable=False),
        sa.Column("paper_url", sa.String(1000), nullable=False),
        sa.Column("doi_or_arxiv_id", sa.String(120), nullable=True),
    )

    op.create_table(
        "briefing_items",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("edition_id", sa.String(64), sa.ForeignKey("editions.id"), nullable=False),
        sa.Column("question_code", sa.String(8), sa.ForeignKey("monitoring_questions.code"), nullable=False),
        sa.Column("event_id", sa.String(64), sa.ForeignKey("events.id"), nullable=True),
        sa.Column("home_section", sa.String(40), nullable=False),
        sa.Column("editorial_tier", sa.String(32), nullable=False),
        sa.Column("epistemic_status", sa.String(32), nullable=False),
        sa.Column("change_type", sa.String(40), nullable=False),
        sa.Column("headline_id", sa.String(360), nullable=False),
        sa.Column("headline_en", sa.String(360), nullable=False),
        sa.Column("what_happened_id", sa.Text(), nullable=False),
        sa.Column("what_happened_en", sa.Text(), nullable=False),
        sa.Column("what_changed_id", sa.Text(), nullable=False),
        sa.Column("what_changed_en", sa.Text(), nullable=False),
        sa.Column("why_it_matters_id", sa.Text(), nullable=False),
        sa.Column("why_it_matters_en", sa.Text(), nullable=False),
        sa.Column("mechanism_id", sa.Text(), nullable=False),
        sa.Column("mechanism_en", sa.Text(), nullable=False),
        sa.Column("actors_json", sa.Text(), nullable=False),
        sa.Column("source_name", sa.String(200), nullable=False),
        sa.Column("source_url", sa.String(1000), nullable=False),
        sa.Column("event_date", sa.Date(), nullable=True),
        sa.Column("published_date", sa.Date(), nullable=True),
        sa.Column("status_label_id", sa.String(160), nullable=False),
        sa.Column("status_label_en", sa.String(160), nullable=False),
        sa.Column("relevance_score", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("qa_status", sa.String(20), nullable=False, server_default="PUBLISHED"),
        sa.Column("legislative_record_id", sa.String(64), sa.ForeignKey("legislative_records.id"), nullable=True),
        sa.Column("scientific_paper_id", sa.String(64), sa.ForeignKey("scientific_papers.id"), nullable=True),
        sa.Column("company_project_id", sa.String(64), sa.ForeignKey("company_projects.id"), nullable=True),
    )
    op.create_index("ix_briefing_items_edition_id", "briefing_items", ["edition_id"])
    op.create_index("ix_briefing_items_question_code", "briefing_items", ["question_code"])

    op.create_table(
        "user_research_notes",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("briefing_item_id", sa.String(64), sa.ForeignKey("briefing_items.id"), nullable=False),
        sa.Column("note_text", sa.Text(), nullable=False),
        sa.Column("linked_item_ids_json", sa.Text(), nullable=False, server_default="[]"),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_user_research_notes_briefing_item_id", "user_research_notes", ["briefing_item_id"])

    mq_table = sa.table(
        "monitoring_questions",
        sa.column("code", sa.String(8)),
        sa.column("number", sa.Integer()),
        sa.column("category_code", sa.String(4)),
        sa.column("category_id", sa.String(160)),
        sa.column("category_en", sa.String(160)),
        sa.column("question_id", sa.Text()),
        sa.column("question_en", sa.Text()),
        sa.column("default_section", sa.String(40)),
        sa.column("domain_type", sa.String(32)),
    )
    op.bulk_insert(
        mq_table,
        [
            {
                "code": q.code,
                "number": q.number,
                "category_code": q.category_code,
                "category_id": q.category_id,
                "category_en": q.category_en,
                "question_id": q.question_id,
                "question_en": q.question_en,
                "default_section": q.default_section,
                "domain_type": q.domain_type,
            }
            for q in PERMANENT_QUESTIONS_150
        ],
    )


def downgrade() -> None:
    op.drop_table("user_research_notes")
    op.drop_table("briefing_items")
    op.drop_table("scientific_papers")
    op.drop_table("company_projects")
    op.drop_table("event_timeline_entries")
    op.drop_table("monitoring_questions")
