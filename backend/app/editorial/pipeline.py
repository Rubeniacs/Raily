from __future__ import annotations

import hashlib
import logging
from datetime import datetime
from typing import Any
from zoneinfo import ZoneInfo

from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.adapters.base import SourceAdapter
from app.adapters.china_official import ChinaOfficialAdapter
from app.adapters.congress import CongressGovAdapter
from app.adapters.federal_register import FederalRegisterAdapter
from app.adapters.indonesia_worldbank import IndonesiaOfficialAdapter, WorldBankMacroAdapter
from app.adapters.personal_open_sources import (
    OpenLibraryBooksAdapter,
    TheConversationAdapter,
    WikimediaHistoryAdapter,
)
from app.config import settings
from app.editorial.qa_gate import (
    compute_event_fingerprint,
    run_editorial_qa_gate,
    should_republish_event,
)
from app.editorial.synthesizer import (
    LLMProvider,
    build_draft_article_from_synthesis,
    get_editorial_synthesizer,
)
from app.models import (
    Article,
    Citation,
    Document,
    Edition,
    Event,
    Evidence,
    ExecutiveAction,
    LegislativeRecord,
    Source,
)
from app.schemas import NormalizedDocument

logger = logging.getLogger("raily.pipeline")

PILLAR_META: dict[str, tuple[str, str, str, str]] = {
    # source_id -> (environment, cadence, pillar_id, pillar_en)
    "us_congress_gov": ("GENERAL", "DAILY", "KONGRES AS", "US CONGRESS"),
    "us_federal_register": ("GENERAL", "DAILY", "GEDUNG PUTIH & FEDERAL REGISTER", "WHITE HOUSE & FEDERAL REGISTER"),
    "cn_state_council": ("GENERAL", "DAILY", "TIONGKOK & INSTITUSI PKT", "CHINA & CCP INSTITUTIONS"),
    "id_institutions_wire": ("GENERAL", "DAILY", "INDONESIA & KEBIJAKAN PUBLIK", "INDONESIA & PUBLIC POLICY"),
    "wb_open_data_v2": ("GENERAL", "MONTHLY", "EKONOMI INTERNASIONAL", "INTERNATIONAL ECONOMICS"),
    "personal_the_conversation": ("PERSONAL", "MONTHLY", "ESAI AKADEMIK & EKONOMI POLITIK", "ACADEMIC ESSAYS & POLITICAL ECONOMY"),
    "personal_wikimedia_history": ("PERSONAL", "MONTHLY", "SEJARAH & EVOLUSI INSTITUSI", "HISTORY & INSTITUTIONAL EVOLUTION"),
    "personal_open_library": ("PERSONAL", "MONTHLY", "BUKU & PENERBITAN INTELEKTUAL", "BOOKS & INTELLECTUAL PUBLISHING"),
}


def default_pipeline_adapters() -> list[SourceAdapter]:
    return [
        IndonesiaOfficialAdapter(),
        FederalRegisterAdapter(),
        CongressGovAdapter(),
        ChinaOfficialAdapter(),
        WorldBankMacroAdapter(),
        TheConversationAdapter(),
        WikimediaHistoryAdapter(),
        OpenLibraryBooksAdapter(),
    ]


def _short_id(prefix: str, seed: str) -> str:
    digest = hashlib.sha256(seed.encode("utf-8")).hexdigest()[:16]
    return f"{prefix}_{digest}"


async def run_and_persist_edition_cycle(
    session: AsyncSession,
    cycle_label: str,
    adapters: list[SourceAdapter] | None = None,
    synthesizer: LLMProvider | None = None,
    limit_per_adapter: int = 3,
) -> dict[str, Any]:
    """
    Phase 4 Full End-to-End Editorial Cycle with PostgreSQL/SQLAlchemy Persistence:
    1. Fetches normalized documents across isolated adapters.
    2. Upserts sources & documents (incrementing revision_number on SHA-256 content changes).
    3. Tracks deterministic Event status fingerprints & suppresses unchanged stories (Section 30).
    4. Synthesizes Indonesian editorial articles via pluggable LLMProvider / grounded synthesizer.
    5. Runs Hard-Fail Editorial QA Gate -> marks PUBLISHED or QUARANTINED (Section 39).
    6. Persists immutable historical Edition record (never overwrites previous editions).
    """
    tz = ZoneInfo(settings.tz)
    now_wib = datetime.now(tz)
    active_adapters = adapters if adapters is not None else default_pipeline_adapters()
    active_synth = synthesizer if synthesizer is not None else get_editorial_synthesizer()

    edition_id = _short_id("ed", f"{now_wib.date().isoformat()}|{cycle_label}|{now_wib.timestamp()}")
    edition = Edition(
        id=edition_id,
        edition_date=now_wib.date(),
        cycle_wib=f"{cycle_label} WIB",
        orientation_id="Ringkasan intelijen institusional dan esai intelektual berbasis sumber primer terbuka.",
        orientation_en="Institutional world intelligence briefing and open-source intellectual newspaper.",
        estimated_read_minutes=5,
        unchanged_suppressed_count=0,
        published_at=now_wib,
    )
    session.add(edition)
    await session.flush()

    published_count = 0
    quarantined_count = 0
    suppressed_count = 0
    adapter_report: dict[str, Any] = {}

    for adapter in active_adapters:
        # 1. Ensure Source registry row exists
        existing_src = await session.get(Source, adapter.source_id)
        if existing_src is None:
            session.add(
                Source(
                    id=adapter.source_id,
                    name=adapter.source_name,
                    category=adapter.category.value,
                    country_code=adapter.country_code,
                    base_url=adapter.base_url,
                )
            )
            await session.flush()

        # 2. Fetch documents with full fault isolation
        try:
            docs = await adapter.fetch_recent(limit=limit_per_adapter)
        except Exception as exc:  # noqa: BLE001
            adapter_report[adapter.source_id] = {"status": "error", "error": str(exc), "documents": 0}
            logger.warning("Adapter %s isolated error: %s", adapter.source_id, exc)
            continue

        adapter_report[adapter.source_id] = {"status": "ok", "documents": len(docs)}
        if not docs:
            continue

        env, cadence, pillar_id, pillar_en = PILLAR_META.get(
            adapter.source_id,
            ("GENERAL", "DAILY", adapter.source_name.upper(), adapter.source_name.upper()),
        )

        # 3. Persist documents & evaluate material change per document
        for doc in docs:
            doc_row = await _upsert_document(session, doc)
            slug = _short_id("evt", f"{adapter.source_id}|{doc.url}")
            new_fp = compute_event_fingerprint(
                pillar=pillar_id,
                institution=doc.institution_name,
                institutional_status=doc.institutional_status or doc.doc_type,
                doc_hashes=[doc.content_hash_sha256],
            )

            existing_evt = (
                await session.execute(select(Event).where(Event.canonical_slug == slug))
            ).scalar_one_or_none()

            if existing_evt is not None:
                existing_evt.latest_retrieved_at = now_wib
                if not should_republish_event(existing_evt.status_fingerprint, new_fp):
                    suppressed_count += 1
                    continue
                existing_evt.status_fingerprint = new_fp
                existing_evt.last_material_change_at = now_wib
                event_row = existing_evt
            else:
                event_row = Event(
                    id=_short_id("ev", f"{slug}|{now_wib.timestamp()}"),
                    canonical_slug=slug,
                    pillar=pillar_id,
                    status_fingerprint=new_fp,
                    first_published_at=now_wib,
                    last_material_change_at=now_wib,
                    latest_retrieved_at=now_wib,
                )
                session.add(event_row)
                await session.flush()

            # 4. Synthesize + Run Hard-Fail Editorial QA Gate
            article_id = _short_id("art", f"{edition_id}|{doc.url}")
            synthesized = await active_synth.synthesize_indonesian_article(
                environment=env,
                pillar=pillar_id,
                documents=[doc],
            )
            draft = build_draft_article_from_synthesis(
                article_id=article_id,
                environment=env,
                cadence=cadence,
                pillar_id=pillar_id,
                documents=[doc],
                synthesized=synthesized,
            )
            qa_result = run_editorial_qa_gate(draft)
            qa_status = "PUBLISHED" if qa_result.passed else "QUARANTINED"

            if qa_result.passed:
                published_count += 1
            else:
                quarantined_count += 1
                logger.warning("Article %s quarantined by QA Gate: %s", article_id, qa_result.reasons)

            article_row = Article(
                id=article_id,
                edition_id=edition_id,
                event_id=event_row.id,
                environment=env,
                cadence=cadence,
                pillar_id=pillar_id,
                pillar_en=pillar_en,
                institution_badge=draft.institution_badge,
                headline_id=draft.headline_id,
                headline_en=str(synthesized.get("headline_en") or draft.headline_id),
                subheadline_id=str(synthesized.get("subheadline_id") or doc.excerpt[:260]),
                subheadline_en=str(synthesized.get("subheadline_en") or doc.excerpt[:260]),
                body_markdown_id=draft.body_markdown_id,
                body_markdown_en=str(synthesized.get("body_markdown_en") or draft.body_markdown_id),
                what_to_watch_next_id=str(
                    synthesized.get("what_to_watch_next_id")
                    or "Pantau pembaruan pada sumber asli."
                ),
                what_to_watch_next_en=str(
                    synthesized.get("what_to_watch_next_en")
                    or "Watch updates at the primary source."
                ),
                read_minutes=max(2, min(10, len(draft.body_markdown_id.split()) // 160 + 2)),
                qa_status=qa_status,
                is_demonstration=False,
            )
            session.add(article_row)
            await session.flush()

            for idx, ev_claim in enumerate(draft.evidences):
                session.add(
                    Evidence(
                        id=_short_id("evi", f"{article_id}|{idx}"),
                        article_id=article_id,
                        document_id=doc_row.id,
                        epistemic_class=ev_claim.epistemic_class.value,
                        statement_id=ev_claim.statement_id,
                        statement_en=ev_claim.statement_en or ev_claim.statement_id,
                        source_ref=ev_claim.source_ref,
                    )
                )

            for idx, cit in enumerate(draft.alternative_sources):
                session.add(
                    Citation(
                        id=_short_id("cit", f"{article_id}|{idx}"),
                        article_id=article_id,
                        title=cit.title,
                        publisher=cit.publisher,
                        url=cit.url,
                        source_category=cit.category.value,
                        is_alternative_reading=True,
                        perspective_id=cit.perspective_id,
                        perspective_en=cit.perspective_en or cit.perspective_id,
                    )
                )

            if adapter.source_id == "us_congress_gov":
                session.add(
                    LegislativeRecord(
                        id=_short_id("leg", article_id),
                        article_id=article_id,
                        bill_number=doc.canonical_title.split(" ")[0][:40],
                        congress_session="119th Congress",
                        chamber="United States Congress",
                        committee=doc.institution_name[:160],
                        stage=(doc.institutional_status or "ACTIVE")[:60],
                        is_enacted_law=bool(doc.is_enacted_law),
                        cbo_summary_id="Lihat catatan resmi Congress.gov untuk skor fiskal CBO terbaru.",
                    )
                )
            elif adapter.source_id == "us_federal_register":
                session.add(
                    ExecutiveAction(
                        id=_short_id("exe", article_id),
                        article_id=article_id,
                        action_type=doc.doc_type[:60],
                        agency=doc.institution_name[:160],
                        legal_authority="Federal Register (NARA)",
                        implementation_status=(doc.institutional_status or doc.doc_type)[:60],
                    )
                )

    edition.unchanged_suppressed_count = suppressed_count
    edition.estimated_read_minutes = max(4, published_count * 3)
    await session.commit()

    return {
        "edition_id": edition_id,
        "cycle_wib": edition.cycle_wib,
        "published_articles": published_count,
        "quarantined_articles": quarantined_count,
        "unchanged_suppressed_count": suppressed_count,
        "adapters": adapter_report,
    }


async def _upsert_document(session: AsyncSession, doc: NormalizedDocument) -> Document:
    existing = (
        await session.execute(select(Document).where(Document.url == doc.url))
    ).scalar_one_or_none()
    if existing is not None:
        existing.retrieved_at = doc.retrieved_at
        if existing.content_hash_sha256 != doc.content_hash_sha256:
            existing.content_hash_sha256 = doc.content_hash_sha256
            existing.raw_excerpt = doc.excerpt
            existing.revision_number += 1
        return existing

    created = Document(
        id=_short_id("doc", doc.url),
        source_id=doc.source_id,
        url=doc.url,
        canonical_title=doc.canonical_title[:500],
        original_language=doc.original_language[:20],
        doc_type=doc.doc_type[:60],
        published_at=doc.published_at,
        retrieved_at=doc.retrieved_at,
        content_hash_sha256=doc.content_hash_sha256,
        raw_excerpt=doc.excerpt,
        revision_number=1,
    )
    session.add(created)
    await session.flush()
    return created
