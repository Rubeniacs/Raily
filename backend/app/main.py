from __future__ import annotations

import asyncio
import hashlib
import json
from datetime import datetime
from typing import Any
from zoneinfo import ZoneInfo

from fastapi import Depends, FastAPI, HTTPException, Query, status
from pydantic import BaseModel, Field
from sqlalchemy import desc, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.adapters.us_states import US_STATE_REGIONS
from app.config import settings
from app.database import get_db
from app.editorial.pipeline import default_pipeline_adapters, run_and_persist_edition_cycle
from app.editorial.v2_selection_engine import (
    ensure_150_questions_seeded,
    run_v2_intelligence_cycle,
)
from app.models import (
    Article,
    BriefingItem,
    Citation,
    CompanyProject,
    Edition,
    EventTimelineEntry,
    Evidence,
    ExecutiveAction,
    LegislativeRecord,
    MonitoringQuestion,
    ScientificPaper,
    Source,
    UserResearchNote,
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


# ---------------------------------------------------------------------------
# MASTER PROMPT V2 — 150 PERMANENT QUESTIONS & INTELLIGENCE DESK ENDPOINTS
# ---------------------------------------------------------------------------

class NoteCreateRequest(BaseModel):
    briefing_item_id: str = Field(..., min_length=3, max_length=64)
    note_text: str = Field(..., min_length=1, max_length=5000)
    linked_item_ids: list[str] = Field(default_factory=list)


async def _serialize_briefing_item(session: AsyncSession, item: BriefingItem) -> dict[str, Any]:
    mq = await session.get(MonitoringQuestion, item.question_code)
    sci = await session.get(ScientificPaper, item.scientific_paper_id) if item.scientific_paper_id else None
    proj = await session.get(CompanyProject, item.company_project_id) if item.company_project_id else None
    timeline = (
        (
            await session.execute(
                select(EventTimelineEntry)
                .where(EventTimelineEntry.event_id == item.event_id)
                .order_by(desc(EventTimelineEntry.recorded_at))
                .limit(5)
            )
        ).scalars().all()
        if item.event_id
        else []
    )
    try:
        actors = json.loads(item.actors_json)
    except json.JSONDecodeError:
        actors = [item.source_name]

    return {
        "id": item.id,
        "edition_id": item.edition_id,
        "question_code": item.question_code,
        "category_code": mq.category_code if mq else "A",
        "category_id": mq.category_id if mq else "",
        "category_en": mq.category_en if mq else "",
        "question_id": mq.question_id if mq else "",
        "question_en": mq.question_en if mq else "",
        "home_section": item.home_section,
        "editorial_tier": item.editorial_tier,
        "epistemic_status": item.epistemic_status,
        "change_type": item.change_type,
        "headline_id": item.headline_id,
        "headline_en": item.headline_en,
        "what_happened_id": item.what_happened_id,
        "what_happened_en": item.what_happened_en,
        "what_changed_id": item.what_changed_id,
        "what_changed_en": item.what_changed_en,
        "why_it_matters_id": item.why_it_matters_id,
        "why_it_matters_en": item.why_it_matters_en,
        "mechanism_id": item.mechanism_id,
        "mechanism_en": item.mechanism_en,
        "actors": actors,
        "source_name": item.source_name,
        "source_url": item.source_url,
        "event_date": item.event_date.isoformat() if item.event_date else None,
        "published_date": item.published_date.isoformat() if item.published_date else None,
        "status_label_id": item.status_label_id,
        "status_label_en": item.status_label_en,
        "relevance_score": item.relevance_score,
        "scientific_paper": (
            {
                "id": sci.id,
                "title": sci.title,
                "authors": sci.authors,
                "institution_lab": sci.institution_lab,
                "published_date": sci.published_date.isoformat() if sci.published_date else None,
                "methodology_id": sci.methodology_id,
                "methodology_en": sci.methodology_en,
                "evidence_summary_id": sci.evidence_summary_id,
                "evidence_summary_en": sci.evidence_summary_en,
                "is_peer_reviewed": sci.is_peer_reviewed,
                "is_replicated": sci.is_replicated,
                "verification_tier": sci.verification_tier,
                "limitations_id": sci.limitations_id,
                "limitations_en": sci.limitations_en,
                "implications_id": sci.implications_id,
                "implications_en": sci.implications_en,
                "paper_url": sci.paper_url,
                "doi_or_arxiv_id": sci.doi_or_arxiv_id,
            }
            if sci
            else None
        ),
        "company_project": (
            {
                "id": proj.id,
                "company_name": proj.company_name,
                "project_name": proj.project_name,
                "intended_purpose_id": proj.intended_purpose_id,
                "intended_purpose_en": proj.intended_purpose_en,
                "stage": proj.stage,
                "previous_stage": proj.previous_stage,
                "technical_novelty_id": proj.technical_novelty_id,
                "technical_novelty_en": proj.technical_novelty_en,
                "infrastructure_or_capex": proj.infrastructure_or_capex,
                "commercial_application_id": proj.commercial_application_id,
                "commercial_application_en": proj.commercial_application_en,
                "competitive_implications_id": proj.competitive_implications_id,
                "competitive_implications_en": proj.competitive_implications_en,
                "claim_vs_evidence_id": proj.claim_vs_evidence_id,
                "claim_vs_evidence_en": proj.claim_vs_evidence_en,
                "evidence_url": proj.evidence_url,
            }
            if proj
            else None
        ),
        "timeline": [
            {
                "previous_status": t.previous_status,
                "current_status": t.current_status,
                "change_type": t.change_type,
                "event_date": t.event_date.isoformat() if t.event_date else None,
                "published_date": t.published_date.isoformat() if t.published_date else None,
            }
            for t in timeline
        ],
    }


@app.get("/v1/briefing/today", dependencies=protected_deps)
async def get_v2_briefing_today(
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    await ensure_150_questions_seeded(session)
    latest_ed = (
        await session.execute(select(Edition).order_by(desc(Edition.published_at)).limit(1))
    ).scalar_one_or_none()
    if latest_ed is None:
        return {
            "monitored_questions": 150,
            "selected_count": 0,
            "must_know_count": 0,
            "quiet_day": True,
            "edition_id": None,
            "edition_date": datetime.now(ZoneInfo(settings.tz)).date().isoformat(),
            "sections": {},
            "items": [],
        }

    rows = (
        await session.execute(
            select(BriefingItem)
            .where(BriefingItem.edition_id == latest_ed.id, BriefingItem.qa_status == "PUBLISHED")
            .order_by(desc(BriefingItem.relevance_score))
        )
    ).scalars().all()

    serialized = [await _serialize_briefing_item(session, r) for r in rows]
    sections: dict[str, list[dict[str, Any]]] = {}
    for item in serialized:
        sections.setdefault(item["home_section"], []).append(item)

    return {
        "monitored_questions": 150,
        "selected_count": len(serialized),
        "must_know_count": sum(1 for i in serialized if i["editorial_tier"] == "MUST_KNOW"),
        "suppressed_duplicates": latest_ed.unchanged_suppressed_count,
        "quiet_day": len(serialized) == 0,
        "edition_id": latest_ed.id,
        "edition_date": latest_ed.edition_date.isoformat(),
        "cycle_wib": latest_ed.cycle_wib,
        "estimated_read_minutes": latest_ed.estimated_read_minutes,
        "sections": sections,
        "items": serialized,
    }


@app.get("/v1/briefing/archive", dependencies=protected_deps)
async def get_v2_briefing_archive(
    cadence: str = Query(default="daily", pattern="^(daily|monthly)$"),
    limit: int = Query(default=30, ge=1, le=90),
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    editions = (
        await session.execute(select(Edition).order_by(desc(Edition.published_at)).limit(limit))
    ).scalars().all()
    entries = []
    for ed in editions:
        count = len(
            (
                await session.execute(
                    select(BriefingItem.id).where(
                        BriefingItem.edition_id == ed.id,
                        BriefingItem.qa_status == "PUBLISHED",
                    )
                )
            ).scalars().all()
        )
        entries.append(
            {
                "edition_id": ed.id,
                "edition_date": ed.edition_date.isoformat(),
                "month_key": ed.edition_date.strftime("%Y-%m"),
                "cycle_wib": ed.cycle_wib,
                "selected_count": count,
                "suppressed_duplicates": ed.unchanged_suppressed_count,
            }
        )
    if cadence == "monthly":
        grouped: dict[str, dict[str, Any]] = {}
        for e in entries:
            mk = e["month_key"]
            if mk not in grouped:
                grouped[mk] = {"month_key": mk, "editions_count": 0, "total_selected_items": 0}
            grouped[mk]["editions_count"] += 1
            grouped[mk]["total_selected_items"] += e["selected_count"]
        return {"cadence": "monthly", "months": list(grouped.values())}
    return {"cadence": "daily", "editions": entries}


@app.get("/v1/questions/150", dependencies=protected_deps)
async def list_150_monitoring_questions(
    category: str | None = Query(default=None, pattern="^[A-J]$"),
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    await ensure_150_questions_seeded(session)
    stmt = select(MonitoringQuestion).order_by(MonitoringQuestion.number)
    if category:
        stmt = stmt.where(MonitoringQuestion.category_code == category)
    rows = (await session.execute(stmt)).scalars().all()
    return {
        "total": len(rows),
        "questions": [
            {
                "code": r.code,
                "number": r.number,
                "category_code": r.category_code,
                "category_id": r.category_id,
                "category_en": r.category_en,
                "question_id": r.question_id,
                "question_en": r.question_en,
                "default_section": r.default_section,
                "domain_type": r.domain_type,
                "has_material_update": r.last_material_change_at is not None,
                "last_material_change_at": r.last_material_change_at.isoformat() if r.last_material_change_at else None,
                "last_status_summary_id": r.last_status_summary_id,
                "last_status_summary_en": r.last_status_summary_en,
            }
            for r in rows
        ],
    }


@app.get("/v1/projects", dependencies=protected_deps)
async def list_company_projects(
    company: str | None = Query(default=None),
    limit: int = Query(default=40, ge=1, le=100),
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    stmt = select(CompanyProject).order_by(desc(CompanyProject.updated_at)).limit(limit)
    if company:
        stmt = stmt.where(CompanyProject.company_name.ilike(f"%{company}%"))
    rows = (await session.execute(stmt)).scalars().all()
    return {
        "total": len(rows),
        "projects": [
            {
                "id": p.id,
                "company_name": p.company_name,
                "project_name": p.project_name,
                "stage": p.stage,
                "previous_stage": p.previous_stage,
                "intended_purpose_id": p.intended_purpose_id,
                "intended_purpose_en": p.intended_purpose_en,
                "claim_vs_evidence_id": p.claim_vs_evidence_id,
                "claim_vs_evidence_en": p.claim_vs_evidence_en,
                "evidence_url": p.evidence_url,
                "updated_at": p.updated_at.isoformat(),
            }
            for p in rows
        ],
    }


@app.get("/v1/science", dependencies=protected_deps)
async def list_scientific_papers(
    peer_reviewed_only: bool = Query(default=False),
    limit: int = Query(default=40, ge=1, le=100),
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    stmt = select(ScientificPaper).order_by(desc(ScientificPaper.published_date)).limit(limit)
    if peer_reviewed_only:
        stmt = stmt.where(ScientificPaper.is_peer_reviewed.is_(True))
    rows = (await session.execute(stmt)).scalars().all()
    return {
        "total": len(rows),
        "papers": [
            {
                "id": s.id,
                "title": s.title,
                "authors": s.authors,
                "institution_lab": s.institution_lab,
                "published_date": s.published_date.isoformat() if s.published_date else None,
                "is_peer_reviewed": s.is_peer_reviewed,
                "is_replicated": s.is_replicated,
                "verification_tier": s.verification_tier,
                "limitations_id": s.limitations_id,
                "limitations_en": s.limitations_en,
                "paper_url": s.paper_url,
            }
            for s in rows
        ],
    }


@app.post("/v1/notes", dependencies=protected_deps)
async def upsert_research_note(
    payload: NoteCreateRequest,
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    item = await session.get(BriefingItem, payload.briefing_item_id)
    if item is None:
        raise HTTPException(status_code=404, detail="Briefing item not found.")
    note_id = f"note_{hashlib.sha256(payload.briefing_item_id.encode('utf-8')).hexdigest()[:16]}"
    now_wib = datetime.now(ZoneInfo(settings.tz))
    existing = await session.get(UserResearchNote, note_id)
    if existing is None:
        existing = UserResearchNote(
            id=note_id,
            briefing_item_id=payload.briefing_item_id,
            note_text=payload.note_text.strip(),
            linked_item_ids_json=json.dumps(payload.linked_item_ids),
            updated_at=now_wib,
        )
        session.add(existing)
    else:
        existing.note_text = payload.note_text.strip()
        existing.linked_item_ids_json = json.dumps(payload.linked_item_ids)
        existing.updated_at = now_wib
    await session.commit()
    return {
        "id": existing.id,
        "briefing_item_id": existing.briefing_item_id,
        "note_text": existing.note_text,
        "linked_item_ids": payload.linked_item_ids,
        "updated_at": existing.updated_at.isoformat(),
    }


@app.get("/v1/notes", dependencies=protected_deps)
async def list_research_notes(
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    rows = (
        await session.execute(select(UserResearchNote).order_by(desc(UserResearchNote.updated_at)))
    ).scalars().all()
    return {
        "total": len(rows),
        "notes": [
            {
                "id": n.id,
                "briefing_item_id": n.briefing_item_id,
                "note_text": n.note_text,
                "linked_item_ids": json.loads(n.linked_item_ids_json or "[]"),
                "updated_at": n.updated_at.isoformat(),
            }
            for n in rows
        ],
    }


@app.post("/v1/admin/v2/trigger", dependencies=protected_deps)
async def trigger_v2_cycle(
    cycle_label: str = Query(default="MANUAL"),
    limit_per_adapter: int = Query(default=4, ge=1, le=10),
    session: AsyncSession = Depends(get_db),
) -> dict[str, Any]:
    return await run_v2_intelligence_cycle(
        session=session,
        cycle_label=cycle_label,
        limit_per_adapter=limit_per_adapter,
    )
