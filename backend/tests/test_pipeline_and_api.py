from __future__ import annotations

from datetime import datetime, timezone
from typing import Any

import pytest
from fastapi.testclient import TestClient
from sqlalchemy.ext.asyncio import AsyncSession, async_sessionmaker, create_async_engine

from app.adapters.base import SourceAdapter
from app.database import get_db
from app.editorial.pipeline import run_and_persist_edition_cycle
from app.editorial.synthesizer import LLMProvider
from app.main import app
from app.models import Base
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory
from app.security import api_rate_limiter


class _StubCongressAdapter(SourceAdapter):
    source_id = "us_congress_gov"
    source_name = "Congress.gov (Stub)"
    category = SourceCategory.PRIMARY_GOV
    country_code = "US"
    base_url = "https://api.congress.gov/v3"

    def __init__(self, status_text: str = "Referred to House Ways and Means") -> None:
        self.status_text = status_text

    async def fetch_recent(self, limit: int = 10) -> list[NormalizedDocument]:
        now = datetime.now(timezone.utc)
        url = "https://www.congress.gov/bill/119th-congress/house-bill/4210"
        return [
            NormalizedDocument(
                source_id=self.source_id,
                url=url,
                canonical_title="H.R. 4210 — Federal Infrastructure Oversight Act",
                original_language="en",
                doc_type="LEGISLATION",
                institution_name="United States Congress",
                published_at=now,
                retrieved_at=now,
                content_hash_sha256=self.sha256_text(f"{url}|{self.status_text}"),
                excerpt="Bill establishing infrastructure oversight reporting requirements in committee markup.",
                epistemic_default=EpistemicClass.VERIFIED_FACT,
                institutional_status=self.status_text,
                is_enacted_law=False,
            )
        ]


class _StubPersonalAdapter(SourceAdapter):
    source_id = "personal_the_conversation"
    source_name = "The Conversation (Stub)"
    category = SourceCategory.ACADEMIC
    country_code = "INTL"
    base_url = "https://theconversation.com"

    async def fetch_recent(self, limit: int = 10) -> list[NormalizedDocument]:
        now = datetime.now(timezone.utc)
        url = "https://theconversation.com/id/pajak-tanah-dan-keuangan-daerah-12345"
        return [
            NormalizedDocument(
                source_id=self.source_id,
                url=url,
                canonical_title="Mengapa Pajak Nilai Tanah Relevan untuk Kota Indonesia",
                original_language="id",
                doc_type="ACADEMIC_ESSAY",
                institution_name="The Conversation Indonesia",
                published_at=now,
                retrieved_at=now,
                content_hash_sha256=self.sha256_text(url),
                excerpt="Analisis ekonomi politik mengenai basis pajak lahan dan pembiayaan infrastruktur publik daerah.",
                epistemic_default=EpistemicClass.ACADEMIC_FINDING,
                institutional_status="PUBLISHED_CC_BY_ND",
            )
        ]


class _HallucinatingSynthesizer(LLMProvider):
    """Simulates a broken LLM claiming an un-enacted bill is law + using example.com."""

    async def synthesize_indonesian_article(
        self,
        environment: str,
        pillar: str,
        documents: list[NormalizedDocument],
    ) -> dict[str, Any]:
        return {
            "headline_id": "Kongres AS Resmi Mengesahkan Undang-Undang Baru",
            "body_markdown_id": "Placeholder body text with pending integration and fabricated claims that exceed minimum length easily for testing quarantine.",
            "evidences": [
                {
                    "epistemic_class": "INTERPRETATION",
                    "statement_id": "Hanya opini tanpa bukti.",
                    "source_ref": "Unknown",
                }
            ],
            "alternative_sources": [
                {
                    "title": "Fake source",
                    "publisher": "Fake",
                    "url": "https://example.com/fabricated",
                    "category": "COMMENTARY",
                    "perspective_id": "Singkat",
                }
            ],
            "claims_enacted_law": True,
        }


@pytest.mark.asyncio
async def test_full_persistence_dedup_quarantine_and_rest_api_endpoints():
    engine = create_async_engine("sqlite+aiosqlite:///:memory:")
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)
    session_factory = async_sessionmaker(engine, expire_on_commit=False, class_=AsyncSession)

    # 1. Cycle 06:00 WIB -> persists General + Personal articles cleanly
    async with session_factory() as session:
        res1 = await run_and_persist_edition_cycle(
            session=session,
            cycle_label="06:00",
            adapters=[_StubCongressAdapter(), _StubPersonalAdapter()],
        )
    assert res1["published_articles"] == 2
    assert res1["quarantined_articles"] == 0
    assert res1["unchanged_suppressed_count"] == 0

    # 2. Cycle 14:00 WIB with UNCHANGED events -> suppresses duplicates cleanly!
    async with session_factory() as session:
        res2 = await run_and_persist_edition_cycle(
            session=session,
            cycle_label="14:00",
            adapters=[_StubCongressAdapter(), _StubPersonalAdapter()],
        )
    assert res2["published_articles"] == 0
    assert res2["unchanged_suppressed_count"] == 2

    # 3. Cycle 22:00 WIB with MATERIAL CHANGE + hallucinating LLM -> QUARANTINED (never published!)
    async with session_factory() as session:
        res3 = await run_and_persist_edition_cycle(
            session=session,
            cycle_label="22:00",
            adapters=[_StubCongressAdapter(status_text="Passed House by recorded vote")],
            synthesizer=_HallucinatingSynthesizer(),
        )
    assert res3["published_articles"] == 0
    assert res3["quarantined_articles"] == 1

    # 4. Verify REST API endpoints (/v1/editions/history, /v1/articles/{id}, /v1/explore/institutions)
    async def _override_get_db():
        async with session_factory() as s:
            yield s

    app.dependency_overrides[get_db] = _override_get_db
    api_rate_limiter.reset()
    try:
        client = TestClient(app)
        hist = client.get("/v1/editions/history")
        assert hist.status_code == 200
        editions = hist.json()["editions"]
        assert len(editions) == 3
        # Cycle 14:00 recorded 2 suppressed duplicates
        assert any(e["unchanged_suppressed_count"] == 2 for e in editions)

        # Latest edition (22:00) has 0 published articles because the hallucinated draft was QUARANTINED!
        latest = client.get("/v1/editions/latest")
        assert latest.status_code == 200
        assert latest.json()["edition_mode"] == "PERSISTED_EDITION"
        assert latest.json()["total_articles"] == 0

        # Verify institutions endpoint lists persisted sources
        inst = client.get("/v1/explore/institutions")
        assert inst.status_code == 200
        assert inst.json()["total_institutions"] >= 2

        # Verify 404 on unknown / quarantined article ID
        not_found = client.get("/v1/articles/nonexistent_article_id")
        assert not_found.status_code == 404
    finally:
        app.dependency_overrides.clear()
        await engine.dispose()


def test_rate_limiter_enforces_429_when_exceeded():
    from app.security import SlidingWindowRateLimiter

    limiter = SlidingWindowRateLimiter(max_requests=3, window_seconds=60)

    class _FakeClient:
        host = "192.168.1.99"

    class _FakeReq:
        client = _FakeClient()

    limiter(_FakeReq())  # type: ignore[arg-type]
    limiter(_FakeReq())  # type: ignore[arg-type]
    limiter(_FakeReq())  # type: ignore[arg-type]
    with pytest.raises(Exception) as exc_info:
        limiter(_FakeReq())  # type: ignore[arg-type]
    assert "429" in str(exc_info.value) or getattr(exc_info.value, "status_code", None) == 429
