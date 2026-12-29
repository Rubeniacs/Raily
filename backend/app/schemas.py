from datetime import datetime
from enum import Enum
from pydantic import BaseModel, Field, HttpUrl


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
    url: HttpUrl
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


class EvidenceClaim(BaseModel):
    epistemic_class: EpistemicClass
    statement_id: str
    statement_en: str = ""
    source_ref: str


class AlternativeSource(BaseModel):
    title: str
    publisher: str
    url: HttpUrl
    category: SourceCategory
    perspective_id: str
    perspective_en: str = ""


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
