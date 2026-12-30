from __future__ import annotations

from datetime import datetime, timezone

import pytest
from httpx import ASGITransport, AsyncClient
from sqlalchemy.ext.asyncio import AsyncSession, async_sessionmaker, create_async_engine

from app.adapters.base import SourceAdapter
from app.adapters.science_research import ArxivScienceAdapter, OpenAlexAcademicAdapter
from app.adapters.tech_companies import TechCompanyResearchAdapter, classify_tech_project_stage
from app.database import get_db
from app.editorial.questions_registry_150 import PERMANENT_QUESTIONS_150, match_best_question
from app.editorial.v2_selection_engine import run_v2_intelligence_cycle
from app.main import app
from app.models import Base
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory


class _MockScienceAdapter(SourceAdapter):
    source_id = "science_arxiv_api"
    source_name = "arXiv Preprint Repository"
    category = SourceCategory.ACADEMIC
    country_code = "GLOBAL"
    base_url = "https://export.arxiv.org/api/query"

    async def fetch_recent(self, limit: int = 4) -> list[NormalizedDocument]:
        now = self.utc_now()
        return [
            NormalizedDocument(
                source_id=self.source_id,
                url="https://arxiv.org/abs/2612.00123",
                canonical_title="Room-Pressure Superconducting Phase Anomaly in Layered Nickelates",
                original_language="en",
                doc_type="PREPRINT",
                institution_name="arXiv (Kim, Patel, Chen)",
                published_at=now,
                retrieved_at=now,
                content_hash_sha256=self.sha256_text("arxiv-2612.00123-v1"),
                excerpt="Experimental condensed matter physics discovery reporting unexpected resistance drop.",
                epistemic_default=EpistemicClass.ACADEMIC_FINDING,
                institutional_status="PREPRINT — NOT YET PEER-REVIEWED",
            )
        ]


class _MockTechAdapter(SourceAdapter):
    source_id = "tech_official_research_feeds"
    source_name = "Official Technology Research & Engineering Feeds"
    category = SourceCategory.OFFICIAL_INSTITUTION
    country_code = "GLOBAL"
    base_url = "https://blogs.nvidia.com/feed/"

    async def fetch_recent(self, limit: int = 4) -> list[NormalizedDocument]:
        now = self.utc_now()
        return [
            NormalizedDocument(
                source_id=self.source_id,
                url="https://blogs.nvidia.com/blog/rubin-packaging-prototype-2026/",
                canonical_title="NVIDIA Demonstrates Co-Packaged Silicon Photonics Prototype for AI Clusters",
                original_language="en",
                doc_type="COMPANY_RESEARCH_RELEASE",
                institution_name="NVIDIA",
                published_at=now,
                retrieved_at=now,
                content_hash_sha256=self.sha256_text("nvidia-photonics-proto"),
                excerpt="Prototype lab demonstration showing optical interconnect energy efficiency for next-gen GPUs.",
                epistemic_default=EpistemicClass.OFFICIAL_STATEMENT,
                institutional_status="PROTOTYPE",
            )
        ]


class _MockCongressAdapter(SourceAdapter):
    source_id = "us_congress_gov"
    source_name = "US Congress"
    category = SourceCategory.PRIMARY_GOV
    country_code = "US"
    base_url = "https://www.congress.gov/"

    async def fetch_recent(self, limit: int = 4) -> list[NormalizedDocument]:
        now = self.utc_now()
        return [
            NormalizedDocument(
                source_id=self.source_id,
                url="https://www.congress.gov/bill/119th-congress/senate-bill/4210",
                canonical_title="S. 4210 — Federal Procurement Transparency and Semiconductor Appropriations Act",
                original_language="en",
                doc_type="BILL",
                institution_name="United States Senate",
                published_at=now,
                retrieved_at=now,
                content_hash_sha256=self.sha256_text("s4210-v1"),
                excerpt="Passed Senate Appropriations Committee with bipartisan amendments on federal contracting.",
                epistemic_default=EpistemicClass.OFFICIAL_STATEMENT,
                institutional_status="COMMITTEE",
            )
        ]


class _EmptyAdapter(SourceAdapter):
    source_id = "empty_quiet_source"
    source_name = "Quiet Institutional Feed"
    category = SourceCategory.PRIMARY_GOV
    country_code = "GLOBAL"
    base_url = "https://example.org/"

    async def fetch_recent(self, limit: int = 4) -> list[NormalizedDocument]:
        return []


def test_150_questions_registry_exact_count_and_no_voc() -> None:
    assert len(PERMANENT_QUESTIONS_150) == 150
    by_cat: dict[str, int] = {}
    for q in PERMANENT_QUESTIONS_150:
        by_cat[q.category_code] = by_cat.get(q.category_code, 0) + 1
        assert q.question_id.strip()
        assert q.question_en.strip()
        assert "voc" not in q.question_id.lower()
        assert "voc" not in q.question_en.lower()
    assert len(by_cat) == 10
    assert all(count == 15 for count in by_cat.values())


def test_tech_stage_classifier_separates_speculative_from_prototype() -> None:
    assert classify_tech_project_stage("Apple reportedly could build robot", "Unconfirmed rumor") == "SPECULATIVE"
    assert classify_tech_project_stage("Google DeepMind lab prototype demonstration", "Experimental demo") == "PROTOTYPE"
    assert classify_tech_project_stage("OpenAI commercial release now available", "Generally available") == "COMMERCIAL_RELEASE"


def test_arxiv_and_openalex_parsers_preserve_peer_review_distinction() -> None:
    arxiv_xml = """<?xml version="1.0" encoding="UTF-8"?>
    <feed xmlns="http://www.w3.org/2005/Atom">
      <entry>
        <id>http://arxiv.org/abs/2612.99999v1</id>
        <published>2026-12-29T10:00:00Z</published>
        <title>Quantum Error Correction Below Threshold</title>
        <summary>Experimental qubit lattice decoding results.</summary>
        <author><name>A. Turing</name></author>
      </entry>
    </feed>"""
    docs = ArxivScienceAdapter().parse_atom(arxiv_xml)
    assert len(docs) == 1
    assert "PREPRINT" in docs[0].institutional_status

    oa_payload = {
        "results": [
            {
                "display_name": "Fiscal Federalism and Municipal Bond Pricing",
                "publication_date": "2026-12-28",
                "cited_by_count": 4,
                "primary_location": {
                    "landing_page_url": "https://doi.org/10.1000/test-fiscal",
                    "source": {"display_name": "Journal of Public Economics"},
                },
                "authorships": [
                    {
                        "author": {"display_name": "E. Ostrom"},
                        "institutions": [{"display_name": "Indiana University"}],
                    }
                ],
            }
        ]
    }
    oa_docs = OpenAlexAcademicAdapter().parse_works(oa_payload)
    assert len(oa_docs) == 1
    assert oa_docs[0].institutional_status == "PEER_REVIEWED"


def test_question_matching_maps_indonesia_danantara() -> None:
    q, score = match_best_question("Tata kelola BUMN dan operasional Danantara diperbarui", category_hint="C")
    assert q.code == "Q040"
    assert score > 2.0


@pytest.mark.asyncio
async def test_v2_pipeline_deduplication_quiet_day_and_api_endpoints() -> None:
    engine = create_async_engine("sqlite+aiosqlite:///:memory:")
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)

    session_factory = async_sessionmaker(engine, expire_on_commit=False, class_=AsyncSession)

    async def _override_get_db():
        async with session_factory() as s:
            yield s

    app.dependency_overrides[get_db] = _override_get_db
    try:
        # 1. Honest quiet day when adapters return 0 items
        async with session_factory() as session:
            quiet_res = await run_v2_intelligence_cycle(
                session=session,
                cycle_label="06:00",
                adapters=[_EmptyAdapter()],
            )
            assert quiet_res["monitored_questions"] == 150
            assert quiet_res["selected_items"] == 0
            assert quiet_res["quiet_day"] is True

        # 2. First populated cycle -> 3 items across Congress, Science, Tech
        async with session_factory() as session:
            res1 = await run_v2_intelligence_cycle(
                session=session,
                cycle_label="14:00",
                adapters=[_MockCongressAdapter(), _MockScienceAdapter(), _MockTechAdapter()],
            )
            assert res1["selected_items"] == 3
            assert res1["suppressed_duplicates"] == 0

        # 3. Second cycle with identical unchanged docs -> all 3 suppressed!
        async with session_factory() as session:
            res2 = await run_v2_intelligence_cycle(
                session=session,
                cycle_label="22:00",
                adapters=[_MockCongressAdapter(), _MockScienceAdapter(), _MockTechAdapter()],
            )
            assert res2["selected_items"] == 0
            assert res2["suppressed_duplicates"] == 3

        # 4. Run fresh cycle with one new doc and verify REST API endpoints
        async with session_factory() as session:
            # Verify via FastAPI TestClient
            transport = ASGITransport(app=app)
            async with AsyncClient(transport=transport, base_url="http://test") as client:
                q_resp = await client.get("/v1/questions/150")
                assert q_resp.status_code == 200
                assert q_resp.json()["total"] == 150

                p_resp = await client.get("/v1/projects")
                assert p_resp.status_code == 200
                assert p_resp.json()["total"] == 1
                assert p_resp.json()["projects"][0]["stage"] == "PROTOTYPE"

                s_resp = await client.get("/v1/science")
                assert s_resp.status_code == 200
                assert s_resp.json()["total"] == 1
                assert s_resp.json()["papers"][0]["is_peer_reviewed"] is False
                assert s_resp.json()["papers"][0]["verification_tier"] == "PREPRINT"

                # Test notes persistence on the briefing item from res1
                from sqlalchemy import select
                from app.models import BriefingItem
                bi = (await session.execute(select(BriefingItem).limit(1))).scalar_one()
                note_resp = await client.post(
                    "/v1/notes",
                    json={
                        "briefing_item_id": bi.id,
                        "note_text": "Hubungkan temuan ini dengan tren belanja modal pusat data 2026.",
                        "linked_item_ids": [],
                    },
                )
                assert note_resp.status_code == 200
                assert "belanja modal" in note_resp.json()["note_text"]
    finally:
        app.dependency_overrides.clear()
        await engine.dispose()
