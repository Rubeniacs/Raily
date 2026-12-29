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
    us_state_code: Mapped[str | None] = mapped_column(String(2), nullable=True)
