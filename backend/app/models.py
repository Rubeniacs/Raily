from __future__ import annotations

from datetime import date, datetime

from sqlalchemy import Boolean, Date, DateTime, ForeignKey, Integer, String, Text, func
from sqlalchemy.orm import DeclarativeBase, Mapped, mapped_column


class Base(DeclarativeBase):
    pass


class Source(Base):
    __tablename__ = "sources"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    name: Mapped[str] = mapped_column(String(200), nullable=False)
    category: Mapped[str] = mapped_column(String(40), nullable=False)
    country_code: Mapped[str] = mapped_column(String(10), nullable=False)
    base_url: Mapped[str] = mapped_column(String(500), nullable=False)
    reliability_notes: Mapped[str | None] = mapped_column(Text, nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=func.now())


class Institution(Base):
    __tablename__ = "institutions"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    name: Mapped[str] = mapped_column(String(200), nullable=False)
    official_name: Mapped[str] = mapped_column(String(240), nullable=False)
    country_code: Mapped[str] = mapped_column(String(10), nullable=False)
    branch: Mapped[str] = mapped_column(String(40), nullable=False)
    parent_id: Mapped[str | None] = mapped_column(ForeignKey("institutions.id"), nullable=True)


class Document(Base):
    __tablename__ = "documents"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    source_id: Mapped[str] = mapped_column(ForeignKey("sources.id"), nullable=False)
    url: Mapped[str] = mapped_column(String(1000), nullable=False, unique=True)
    canonical_title: Mapped[str] = mapped_column(String(500), nullable=False)
    original_language: Mapped[str] = mapped_column(String(20), default="en")
    doc_type: Mapped[str] = mapped_column(String(60), nullable=False)
    published_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    retrieved_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    content_hash_sha256: Mapped[str] = mapped_column(String(64), nullable=False, index=True)
    raw_excerpt: Mapped[str | None] = mapped_column(Text, nullable=True)
    revision_number: Mapped[int] = mapped_column(Integer, default=1)


class Event(Base):
    __tablename__ = "events"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    canonical_slug: Mapped[str] = mapped_column(String(160), nullable=False, unique=True)
    pillar: Mapped[str] = mapped_column(String(60), nullable=False)
    status_fingerprint: Mapped[str] = mapped_column(String(64), nullable=False)
    first_published_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    last_material_change_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    latest_retrieved_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)


class USState(Base):
    __tablename__ = "us_states"

    code: Mapped[str] = mapped_column(String(2), primary_key=True)
    name: Mapped[str] = mapped_column(String(60), nullable=False)
    census_region: Mapped[str] = mapped_column(String(20), nullable=False)


class Edition(Base):
    __tablename__ = "editions"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    edition_date: Mapped[date] = mapped_column(Date, nullable=False)
    cycle_wib: Mapped[str] = mapped_column(String(16), nullable=False)
    orientation_id: Mapped[str] = mapped_column(Text, nullable=False)
    orientation_en: Mapped[str] = mapped_column(Text, nullable=False)
    estimated_read_minutes: Mapped[int] = mapped_column(Integer, nullable=False)
    unchanged_suppressed_count: Mapped[int] = mapped_column(Integer, default=0)
    published_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)


class Article(Base):
    __tablename__ = "articles"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    edition_id: Mapped[str] = mapped_column(ForeignKey("editions.id"), nullable=False)
    event_id: Mapped[str | None] = mapped_column(ForeignKey("events.id"), nullable=True)
    environment: Mapped[str] = mapped_column(String(20), nullable=False)
    cadence: Mapped[str] = mapped_column(String(20), nullable=False)
    pillar_id: Mapped[str] = mapped_column(String(120), nullable=False)
    pillar_en: Mapped[str] = mapped_column(String(120), nullable=False)
    institution_badge: Mapped[str] = mapped_column(String(200), nullable=False)
    headline_id: Mapped[str] = mapped_column(String(360), nullable=False)
    headline_en: Mapped[str] = mapped_column(String(360), nullable=False)
    subheadline_id: Mapped[str] = mapped_column(Text, nullable=False)
    subheadline_en: Mapped[str] = mapped_column(Text, nullable=False)
    body_markdown_id: Mapped[str] = mapped_column(Text, nullable=False)
    body_markdown_en: Mapped[str] = mapped_column(Text, nullable=False)
    what_to_watch_next_id: Mapped[str] = mapped_column(Text, nullable=False)
    what_to_watch_next_en: Mapped[str] = mapped_column(Text, nullable=False)
    read_minutes: Mapped[int] = mapped_column(Integer, nullable=False)
    qa_status: Mapped[str] = mapped_column(String(20), default="PENDING")
    is_demonstration: Mapped[bool] = mapped_column(Boolean, default=False)
    us_state_code: Mapped[str | None] = mapped_column(ForeignKey("us_states.code"), nullable=True)


class LegislativeRecord(Base):
    __tablename__ = "legislative_records"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    article_id: Mapped[str | None] = mapped_column(ForeignKey("articles.id"), nullable=True)
    bill_number: Mapped[str] = mapped_column(String(40), nullable=False)
    congress_session: Mapped[str] = mapped_column(String(40), nullable=False)
    chamber: Mapped[str] = mapped_column(String(40), nullable=False)
    committee: Mapped[str] = mapped_column(String(160), nullable=False)
    stage: Mapped[str] = mapped_column(String(60), nullable=False)
    is_enacted_law: Mapped[bool] = mapped_column(Boolean, default=False)
    cbo_summary_id: Mapped[str | None] = mapped_column(Text, nullable=True)
    last_action_date: Mapped[date | None] = mapped_column(Date, nullable=True)


class ExecutiveAction(Base):
    __tablename__ = "executive_actions"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    article_id: Mapped[str | None] = mapped_column(ForeignKey("articles.id"), nullable=True)
    action_type: Mapped[str] = mapped_column(String(60), nullable=False)
    agency: Mapped[str] = mapped_column(String(160), nullable=False)
    legal_authority: Mapped[str] = mapped_column(String(240), nullable=False)
    federal_register_doc_num: Mapped[str | None] = mapped_column(String(60), nullable=True)
    implementation_status: Mapped[str] = mapped_column(String(60), nullable=False)
    court_challenge_status: Mapped[str | None] = mapped_column(Text, nullable=True)


class Evidence(Base):
    __tablename__ = "evidences"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    article_id: Mapped[str] = mapped_column(ForeignKey("articles.id"), nullable=False)
    document_id: Mapped[str | None] = mapped_column(ForeignKey("documents.id"), nullable=True)
    epistemic_class: Mapped[str] = mapped_column(String(32), nullable=False)
    statement_id: Mapped[str] = mapped_column(Text, nullable=False)
    statement_en: Mapped[str] = mapped_column(Text, nullable=False)
    source_ref: Mapped[str] = mapped_column(String(240), nullable=False)


class Citation(Base):
    __tablename__ = "citations"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    article_id: Mapped[str] = mapped_column(ForeignKey("articles.id"), nullable=False)
    title: Mapped[str] = mapped_column(String(300), nullable=False)
    publisher: Mapped[str] = mapped_column(String(160), nullable=False)
    url: Mapped[str] = mapped_column(String(1000), nullable=False)
    source_category: Mapped[str] = mapped_column(String(40), nullable=False)
    is_alternative_reading: Mapped[bool] = mapped_column(Boolean, default=True)
    perspective_id: Mapped[str] = mapped_column(Text, nullable=False)
    perspective_en: Mapped[str] = mapped_column(Text, nullable=False)


class StateCoverage(Base):
    __tablename__ = "state_coverage"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    state_code: Mapped[str] = mapped_column(ForeignKey("us_states.code"), nullable=False)
    edition_id: Mapped[str] = mapped_column(ForeignKey("editions.id"), nullable=False)
    article_id: Mapped[str] = mapped_column(ForeignKey("articles.id"), nullable=False)
    policy_domain: Mapped[str] = mapped_column(String(80), nullable=False)
    published_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)


class MonitoringQuestion(Base):
    __tablename__ = "monitoring_questions"

    code: Mapped[str] = mapped_column(String(8), primary_key=True)  # Q001..Q150
    number: Mapped[int] = mapped_column(Integer, nullable=False, unique=True)
    category_code: Mapped[str] = mapped_column(String(4), nullable=False, index=True)
    category_id: Mapped[str] = mapped_column(String(160), nullable=False)
    category_en: Mapped[str] = mapped_column(String(160), nullable=False)
    question_id: Mapped[str] = mapped_column(Text, nullable=False)
    question_en: Mapped[str] = mapped_column(Text, nullable=False)
    default_section: Mapped[str] = mapped_column(String(40), nullable=False)
    domain_type: Mapped[str] = mapped_column(String(32), nullable=False)
    last_material_change_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    last_change_hash: Mapped[str | None] = mapped_column(String(64), nullable=True)
    last_status_summary_id: Mapped[str | None] = mapped_column(Text, nullable=True)
    last_status_summary_en: Mapped[str | None] = mapped_column(Text, nullable=True)


class EventTimelineEntry(Base):
    __tablename__ = "event_timeline_entries"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    event_id: Mapped[str] = mapped_column(ForeignKey("events.id"), nullable=False, index=True)
    question_code: Mapped[str | None] = mapped_column(ForeignKey("monitoring_questions.code"), nullable=True)
    previous_status: Mapped[str] = mapped_column(String(120), nullable=False)
    current_status: Mapped[str] = mapped_column(String(120), nullable=False)
    change_type: Mapped[str] = mapped_column(String(40), nullable=False)
    event_date: Mapped[date | None] = mapped_column(Date, nullable=True)
    published_date: Mapped[date | None] = mapped_column(Date, nullable=True)
    source_url: Mapped[str] = mapped_column(String(1000), nullable=False)
    recorded_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)


class CompanyProject(Base):
    __tablename__ = "company_projects"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    company_name: Mapped[str] = mapped_column(String(120), nullable=False, index=True)
    project_name: Mapped[str] = mapped_column(String(240), nullable=False)
    intended_purpose_id: Mapped[str] = mapped_column(Text, nullable=False)
    intended_purpose_en: Mapped[str] = mapped_column(Text, nullable=False)
    stage: Mapped[str] = mapped_column(String(40), nullable=False)  # ANNOUNCED..COMMERCIAL_RELEASE | SPECULATIVE
    previous_stage: Mapped[str | None] = mapped_column(String(40), nullable=True)
    technical_novelty_id: Mapped[str] = mapped_column(Text, nullable=False)
    technical_novelty_en: Mapped[str] = mapped_column(Text, nullable=False)
    infrastructure_or_capex: Mapped[str] = mapped_column(Text, nullable=False)
    commercial_application_id: Mapped[str] = mapped_column(Text, nullable=False)
    commercial_application_en: Mapped[str] = mapped_column(Text, nullable=False)
    competitive_implications_id: Mapped[str] = mapped_column(Text, nullable=False)
    competitive_implications_en: Mapped[str] = mapped_column(Text, nullable=False)
    claim_vs_evidence_id: Mapped[str] = mapped_column(Text, nullable=False)
    claim_vs_evidence_en: Mapped[str] = mapped_column(Text, nullable=False)
    evidence_url: Mapped[str] = mapped_column(String(1000), nullable=False)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)


class ScientificPaper(Base):
    __tablename__ = "scientific_papers"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    title: Mapped[str] = mapped_column(String(400), nullable=False)
    authors: Mapped[str] = mapped_column(String(400), nullable=False)
    institution_lab: Mapped[str] = mapped_column(String(260), nullable=False)
    published_date: Mapped[date | None] = mapped_column(Date, nullable=True)
    methodology_id: Mapped[str] = mapped_column(Text, nullable=False)
    methodology_en: Mapped[str] = mapped_column(Text, nullable=False)
    evidence_summary_id: Mapped[str] = mapped_column(Text, nullable=False)
    evidence_summary_en: Mapped[str] = mapped_column(Text, nullable=False)
    is_peer_reviewed: Mapped[bool] = mapped_column(Boolean, default=False)
    is_replicated: Mapped[bool] = mapped_column(Boolean, default=False)
    verification_tier: Mapped[str] = mapped_column(String(40), nullable=False)  # PEER_REVIEWED | PREPRINT | EXPERIMENTAL_RESULT | THEORETICAL | REPLICATED
    limitations_id: Mapped[str] = mapped_column(Text, nullable=False)
    limitations_en: Mapped[str] = mapped_column(Text, nullable=False)
    implications_id: Mapped[str] = mapped_column(Text, nullable=False)
    implications_en: Mapped[str] = mapped_column(Text, nullable=False)
    paper_url: Mapped[str] = mapped_column(String(1000), nullable=False)
    doi_or_arxiv_id: Mapped[str | None] = mapped_column(String(120), nullable=True)


class BriefingItem(Base):
    __tablename__ = "briefing_items"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    edition_id: Mapped[str] = mapped_column(ForeignKey("editions.id"), nullable=False, index=True)
    question_code: Mapped[str] = mapped_column(ForeignKey("monitoring_questions.code"), nullable=False, index=True)
    event_id: Mapped[str | None] = mapped_column(ForeignKey("events.id"), nullable=True)
    home_section: Mapped[str] = mapped_column(String(40), nullable=False)
    editorial_tier: Mapped[str] = mapped_column(String(32), nullable=False)  # MUST_KNOW | WORTH_UNDERSTANDING | RESEARCH_LATER
    epistemic_status: Mapped[str] = mapped_column(String(32), nullable=False)  # CONFIRMED | PROPOSED | EXPERIMENTAL | SPECULATIVE
    change_type: Mapped[str] = mapped_column(String(40), nullable=False)
    headline_id: Mapped[str] = mapped_column(String(360), nullable=False)
    headline_en: Mapped[str] = mapped_column(String(360), nullable=False)
    what_happened_id: Mapped[str] = mapped_column(Text, nullable=False)
    what_happened_en: Mapped[str] = mapped_column(Text, nullable=False)
    what_changed_id: Mapped[str] = mapped_column(Text, nullable=False)
    what_changed_en: Mapped[str] = mapped_column(Text, nullable=False)
    why_it_matters_id: Mapped[str] = mapped_column(Text, nullable=False)
    why_it_matters_en: Mapped[str] = mapped_column(Text, nullable=False)
    mechanism_id: Mapped[str] = mapped_column(Text, nullable=False)
    mechanism_en: Mapped[str] = mapped_column(Text, nullable=False)
    actors_json: Mapped[str] = mapped_column(Text, nullable=False)  # JSON list of strings
    source_name: Mapped[str] = mapped_column(String(200), nullable=False)
    source_url: Mapped[str] = mapped_column(String(1000), nullable=False)
    event_date: Mapped[date | None] = mapped_column(Date, nullable=True)
    published_date: Mapped[date | None] = mapped_column(Date, nullable=True)
    status_label_id: Mapped[str] = mapped_column(String(160), nullable=False)
    status_label_en: Mapped[str] = mapped_column(String(160), nullable=False)
    relevance_score: Mapped[int] = mapped_column(Integer, default=0)
    qa_status: Mapped[str] = mapped_column(String(20), default="PUBLISHED")
    legislative_record_id: Mapped[str | None] = mapped_column(ForeignKey("legislative_records.id"), nullable=True)
    scientific_paper_id: Mapped[str | None] = mapped_column(ForeignKey("scientific_papers.id"), nullable=True)
    company_project_id: Mapped[str | None] = mapped_column(ForeignKey("company_projects.id"), nullable=True)


class UserResearchNote(Base):
    __tablename__ = "user_research_notes"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    briefing_item_id: Mapped[str] = mapped_column(ForeignKey("briefing_items.id"), nullable=False, index=True)
    note_text: Mapped[str] = mapped_column(Text, nullable=False)
    linked_item_ids_json: Mapped[str] = mapped_column(Text, default="[]")
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
