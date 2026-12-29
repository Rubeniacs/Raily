from __future__ import annotations

import asyncio
from datetime import datetime
from typing import Any
from zoneinfo import ZoneInfo

from fastapi import Depends, FastAPI, HTTPException, Query, status
from sqlalchemy import desc, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.adapters.us_states import US_STATE_REGIONS
from app.config import settings
from app.database import get_db
from app.editorial.pipeline import default_pipeline_adapters, run_and_persist_edition_cycle
from app.models import (
    Article,
    Citation,
    Edition,
    Evidence,
    ExecutiveAction,
    LegislativeRecord,
    Source,
)
from app.security import api_rate_limiter, verify_client_token

app = FastAPI(
    title="Raily Editorial Intelligence API",
    version="1.0.0",
    description="Backend API for Raily's 8-hour institutional research, provenance registry, Hard-Fail Editorial QA, and grounded Indonesian editions.",
)

protected_deps = [Depends(verify_client_token), Depends(api_rate_limiter)]


async def _serialize_article(session: AsyncSession, article: Article) -> dict[str, Any]:
    evidences = (
        await session.execute(select(Evidence).where(Evidence.article_id == article.id))
    ).scalars().all()
    citations = (
        await session.execute(select(Citation).where(Citation.article_id == article.id))
    ).scalars().all()
    legislative = (
        await session.execute(select(LegislativeRecord).where(LegislativeRecord.article_id == article.id))
    ).scalar_one_or_none()
    executive = (
        await session.execute(select(ExecutiveAction).where(ExecutiveAction.article_id == article.id))
    ).scalar_one_or_none()

    return {
        "id": article.id,
        "edition_id": article.edition_id,
        "environment": article.environment,
        "cadence": article.cadence,
        "pillar_id": article.pillar_id,
        "pillar_en": article.pillar_en,
        "institution_badge": article.institution_badge,
        "headline_id": article.headline_id,
        "headline_en": article.headline_en,
        "subheadline_id": article.subheadline_id,
        "subheadline_en": article.subheadline_en,
        "body_markdown_id": article.body_markdown_id,
        "body_markdown_en": article.body_markdown_en,
        "what_to_watch_next_id": article.what_to_watch_next_id,
        "what_to_watch_next_en": article.what_to_watch_next_en,
        "read_minutes": article.read_minutes,
        "qa_status": article.qa_status,
        "is_demonstration": article.is_demonstration,
        "us_state_code": article.us_state_code,
        "evidences": [
            {
                "epistemic_class": e.epistemic_class,
                "statement_id": e.statement_id,
                "statement_en": e.statement_en,
                "source_ref": e.source_ref,
            }
            for e in evidences
        ],
        "citations": [
            {
                "title": c.title,
                "publisher": c.publisher,
                "url": c.url,
                "source_category": c.source_category,
                "perspective_id": c.perspective_id,
                "perspective_en": c.perspective_en,
            }
            for c in citations
        ],
        "legislative_record": (
            {
                "bill_number": legislative.bill_number,
                "congress_session": legislative.congress_session,
                "chamber": legislative.chamber,
                "committee": legislative.committee,
                "stage": legislative.stage,
                "is_enacted_law": legislative.is_enacted_law,
                "cbo_summary_id": legislative.cbo_summary_id,
            }
            if legislative
            else None
        ),
        "executive_action": (
            {
                "action_type": executive.action_type,
                "agency": executive.agency,
                "legal_authority": executive.legal_authority,
                "implementation_status": executive.implementation_status,
                "court_challenge_status": executive.court_challenge_status,
            }
            if executive
            else None
        ),
    }


@app.get("/healthz")
async def healthz() -> dict[str, Any]:
    now_wib = datetime.now(ZoneInfo(settings.tz))
    return {
        "status": "ok",
        "service": "raily-backend",
        "version": app.version,
        "timezone": settings.tz,
        "server_time_wib": now_wib.isoformat(),
        "scheduled_cycles_wib": settings.edition_cycles_wib,
        "llm_provider": settings.llm_provider,
        "llm_configured": bool(settings.llm_api_key),
    }


@app.get("/v1/sources/registry", dependencies=protected_deps)
async def sources_registry() -> dict[str, Any]:
    adapters = default_pipeline_adapters()
    return {
        "total_sources": len(adapters),
        "sources": [
            {
                "id": a.source_id,
                "name": a.source_name,
                "category": a.category.value,
                "country_code": a.country_code,
                "base_url": a.base_url,
            }
            for a in adapters
        ],
    }


@app.get("/v1/explore/us-states", dependencies=protected_deps)
async def explore_us_states() -> dict[str, Any]:
    by_region: dict[str, list[str]] = {"NORTHEAST": [], "MIDWEST": [], "SOUTH": [], "WEST": []}
    for code, region in US_STATE_REGIONS.items():
        by_region[region].append(code)
    return {
        "total_states": len(US_STATE_REGIONS),
        "regions": by_region,
    }


@app.get("/v1/explore/us-states/{state_code}", dependencies=protected_deps)
async def explore_us_state_detail(
    state_code: str,
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    code = state_code.upper()
    if code not in US_STATE_REGIONS:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Unknown US state code: {state_code}")
    articles: list[dict[str, Any]] = []
    try:
        rows = (
            await session.execute(
                select(Article)
                .where(Article.us_state_code == code, Article.qa_status == "PUBLISHED")
                .limit(20)
            )
        ).scalars().all()
        articles = [await _serialize_article(session, r) for r in rows]
    except Exception:  # noqa: BLE001
        articles = []
    return {
        "state_code": code,
        "census_region": US_STATE_REGIONS[code],
        "published_articles": articles,
    }


@app.get("/v1/explore/institutions", dependencies=protected_deps)
async def explore_institutions(session: AsyncSession = Depends(get_db)) -> dict[str, Any]:
    items: list[dict[str, Any]] = []
    try:
        sources = (await session.execute(select(Source))).scalars().all()
        items = [
            {
                "id": s.id,
                "name": s.name,
                "category": s.category,
                "country_code": s.country_code,
                "base_url": s.base_url,
            }
            for s in sources
        ]
    except Exception:  # noqa: BLE001
        items = []

    if not items:
        items = [
            {
                "id": a.source_id,
                "name": a.source_name,
                "category": a.category.value,
                "country_code": a.country_code,
                "base_url": a.base_url,
            }
            for a in default_pipeline_adapters()
        ]
    return {"total_institutions": len(items), "institutions": items}


@app.get("/v1/editions/latest", dependencies=protected_deps)
async def latest_live_edition(
    limit_per_source: int = Query(default=4, ge=1, le=10),
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    """
    Returns the latest QA-passed published Edition from PostgreSQL (with General & Personal articles,
    epistemic evidence, and 'Baca versi lain' citations). If no persisted edition exists yet, falls
    back cleanly to live parallel open-source retrieval.
    """
    now_wib = datetime.now(ZoneInfo(settings.tz))
    try:
        latest_ed = (
            await session.execute(select(Edition).order_by(desc(Edition.published_at)).limit(1))
        ).scalar_one_or_none()
        if latest_ed is not None:
            rows = (
                await session.execute(
                    select(Article).where(
                        Article.edition_id == latest_ed.id,
                        Article.qa_status == "PUBLISHED",
                    )
                )
            ).scalars().all()
            serialized = [await _serialize_article(session, r) for r in rows]
            return {
                "edition_mode": "PERSISTED_EDITION",
                "edition_id": latest_ed.id,
                "edition_date": latest_ed.edition_date.isoformat(),
                "cycle_wib": latest_ed.cycle_wib,
                "orientation_id": latest_ed.orientation_id,
                "orientation_en": latest_ed.orientation_en,
                "estimated_read_minutes": latest_ed.estimated_read_minutes,
                "unchanged_suppressed_count": latest_ed.unchanged_suppressed_count,
                "published_at": latest_ed.published_at.isoformat(),
                "general_articles": [a for a in serialized if a["environment"] == "GENERAL"],
                "personal_articles": [a for a in serialized if a["environment"] == "PERSONAL"],
                "total_articles": len(serialized),
            }
    except Exception:  # noqa: BLE001
        pass

    # Stateless live open-source fallback when Postgres has no editions yet
    adapters = default_pipeline_adapters()

    async def _run_one(adapter: Any) -> tuple[str, list[dict[str, Any]], str | None]:
        try:
            docs = await adapter.fetch_recent(limit=limit_per_source)
            return adapter.source_id, [d.model_dump(mode="json") for d in docs], None
        except Exception as exc:  # noqa: BLE001
            return adapter.source_id, [], str(exc)

    results = await asyncio.gather(*(_run_one(a) for a in adapters))
    documents: list[dict[str, Any]] = []
    source_status: dict[str, Any] = {}
    for src_id, docs, err in results:
        documents.extend(docs)
        source_status[src_id] = {"count": len(docs), "status": "error" if err else "live", "error": err}

    return {
        "edition_mode": "LIVE_OPEN_SOURCE_DIRECT",
        "retrieved_at_wib": now_wib.isoformat(),
        "total_documents": len(documents),
        "source_status": source_status,
        "documents": documents,
    }


@app.get("/v1/editions/history", dependencies=protected_deps)
async def editions_history(
    limit: int = Query(default=20, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    editions = (
        await session.execute(
            select(Edition).order_by(desc(Edition.published_at)).offset(offset).limit(limit)
        )
    ).scalars().all()
    items = []
    for ed in editions:
        pub_count = len(
            (
                await session.execute(
                    select(Article.id).where(
                        Article.edition_id == ed.id,
                        Article.qa_status == "PUBLISHED",
                    )
                )
            ).scalars().all()
        )
        items.append(
            {
                "id": ed.id,
                "edition_date": ed.edition_date.isoformat(),
                "cycle_wib": ed.cycle_wib,
                "orientation_id": ed.orientation_id,
                "orientation_en": ed.orientation_en,
                "estimated_read_minutes": ed.estimated_read_minutes,
                "unchanged_suppressed_count": ed.unchanged_suppressed_count,
                "published_articles_count": pub_count,
                "published_at": ed.published_at.isoformat(),
            }
        )
    return {"total": len(items), "editions": items}


@app.get("/v1/articles/{article_id}", dependencies=protected_deps)
async def get_article_detail(
    article_id: str,
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    article = await session.get(Article, article_id)
    if article is None or article.qa_status != "PUBLISHED":
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Published article not found.",
        )
    return await _serialize_article(session, article)


@app.post("/v1/admin/cycles/trigger", dependencies=protected_deps)
async def trigger_editorial_cycle(
    cycle_label: str = Query(default="MANUAL"),
    limit_per_adapter: int = Query(default=3, ge=1, le=8),
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    return await run_and_persist_edition_cycle(
        session=session,
        cycle_label=cycle_label,
        limit_per_adapter=limit_per_adapter,
    )
