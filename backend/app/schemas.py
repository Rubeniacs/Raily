from __future__ import annotations

from datetime import datetime
from enum import Enum
from urllib.parse import urlparse

from pydantic import BaseModel, Field, field_validator


def _validate_http_url(value: str) -> str:
    cleaned = value.strip()
    parsed = urlparse(cleaned)
    if parsed.scheme not in {"http", "https"} or not parsed.netloc:
        raise ValueError(f"Invalid URL (must include http/https scheme and host): {value}")
    return cleaned


class EpistemicClass(str, Enum):
    VERIFIED_FACT = "VERIFIED_FACT"
    OFFICIAL_STATEMENT = "OFFICIAL_STATEMENT"
    STATISTICAL_DATA = "STATISTICAL_DATA"
    ACADEMIC_FINDING = "ACADEMIC_FINDING"
    INTERPRETATION = "INTERPRETATION"
    DISPUTED = "DISPUTED"


class SourceCategory(str, Enum):
    PRIMARY_GOV = "PRIMARY_GOV"
    OFFICIAL_INSTITUTION = "OFFICIAL_INSTITUTION"
    STATISTICAL_DB = "STATISTICAL_DB"
    ACADEMIC = "ACADEMIC"
    JOURNALISM = "JOURNALISM"
    COMMENTARY = "COMMENTARY"


class NormalizedDocument(BaseModel):
    source_id: str
    url: str
    canonical_title: str
    original_language: str = "en"
    doc_type: str
    institution_name: str
    published_at: datetime | None = None
    retrieved_at: datetime
    content_hash_sha256: str
    excerpt: str = ""
    epistemic_default: EpistemicClass = EpistemicClass.OFFICIAL_STATEMENT
    institutional_status: str = ""
    is_enacted_law: bool | None = None

    @field_validator("url")
    @classmethod
    def validate_url(cls, value: str) -> str:
        return _validate_http_url(value)


class EvidenceClaim(BaseModel):
    epistemic_class: EpistemicClass
    statement_id: str
    statement_en: str = ""
    source_ref: str


class AlternativeSource(BaseModel):
    title: str
    publisher: str
    url: str
    category: SourceCategory
    perspective_id: str
    perspective_en: str = ""

    @field_validator("url")
    @classmethod
    def validate_url(cls, value: str) -> str:
        return _validate_http_url(value)


class DraftArticle(BaseModel):
    id: str
    environment: str = Field(..., pattern="^(GENERAL|PERSONAL)$")
    cadence: str = Field(..., pattern="^(DAILY|MONTHLY)$")
    pillar_id: str
    institution_badge: str
    headline_id: str
    body_markdown_id: str
    evidences: list[EvidenceClaim]
    alternative_sources: list[AlternativeSource]
    status_fingerprint: str
    is_demonstration: bool = False
    claims_enacted_law: bool = False
    verified_enacted_law: bool | None = None


class QAResult(BaseModel):
    passed: bool
    reasons: list[str] = Field(default_factory=list)
