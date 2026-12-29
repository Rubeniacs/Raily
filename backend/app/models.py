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
