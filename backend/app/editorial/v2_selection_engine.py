from __future__ import annotations

import hashlib
import json
import logging
from dataclasses import dataclass
from datetime import date, datetime
from typing import Any
from zoneinfo import ZoneInfo

from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.adapters.base import SourceAdapter
from app.adapters.china_official import ChinaOfficialAdapter
from app.adapters.congress import CongressGovAdapter
from app.adapters.federal_register import FederalRegisterAdapter
from app.adapters.global_economy import GlobalInstitutionsEconomyAdapter
from app.adapters.indonesia_worldbank import IndonesiaOfficialAdapter, WorldBankMacroAdapter
from app.adapters.science_research import ArxivScienceAdapter, OpenAlexAcademicAdapter
from app.adapters.tech_companies import TechCompanyResearchAdapter, classify_tech_project_stage
from app.config import settings
from app.editorial.qa_gate import compute_event_fingerprint, should_republish_event
from app.editorial.questions_registry_150 import (
    MONITORED_TECH_COMPANIES,
    PERMANENT_QUESTIONS_150,
    MonitoringQuestionDef,
    match_best_question,
)
from app.models import (
    BriefingItem,
    CompanyProject,
    Document,
    Edition,
    Event,
    EventTimelineEntry,
    MonitoringQuestion,
    ScientificPaper,
    Source,
)
from app.schemas import NormalizedDocument

logger = logging.getLogger("raily.v2_engine")

SOURCE_CATEGORY_HINTS: dict[str, str] = {
    "us_congress_gov": "A",
    "us_federal_register": "B",
    "id_institutions_wire": "C",
    "cn_state_council": "E",
    "wb_open_data_v2": "F",
    "global_institutions_economy": "F",
    "tech_official_research_feeds": "G",
    "science_arxiv_api": "H",
    "academic_openalex_api": "J",
}

VALID_EPISTEMIC_STATUSES = {"CONFIRMED", "PROPOSED", "EXPERIMENTAL", "SPECULATIVE"}


def default_v2_adapters() -> list[SourceAdapter]:
    return [
        CongressGovAdapter(),
        FederalRegisterAdapter(),
        IndonesiaOfficialAdapter(),
        ChinaOfficialAdapter(),
        GlobalInstitutionsEconomyAdapter(),
        WorldBankMacroAdapter(),
        TechCompanyResearchAdapter(),
        ArxivScienceAdapter(),
        OpenAlexAcademicAdapter(),
    ]


def _short_id(prefix: str, seed: str) -> str:
    return f"{prefix}_{hashlib.sha256(seed.encode('utf-8')).hexdigest()[:16]}"


@dataclass
class ScoredCandidate:
    doc: NormalizedDocument
    question: MonitoringQuestionDef
    event_row: Event
    change_type: str
    previous_status: str
    current_status: str
    epistemic_status: str
    score: int
    editorial_tier: str
    home_section: str


async def ensure_150_questions_seeded(session: AsyncSession) -> None:
    existing = (await session.execute(select(MonitoringQuestion.code))).scalars().all()
    existing_set = set(existing)
    if len(existing_set) >= 150:
        return
    for q in PERMANENT_QUESTIONS_150:
        if q.code not in existing_set:
            session.add(
                MonitoringQuestion(
                    code=q.code,
                    number=q.number,
                    category_code=q.category_code,
                    category_id=q.category_id,
                    category_en=q.category_en,
                    question_id=q.question_id,
                    question_en=q.question_en,
                    default_section=q.default_section,
                    domain_type=q.domain_type,
                )
            )
    await session.flush()


def infer_epistemic_status(doc: NormalizedDocument, question: MonitoringQuestionDef) -> str:
    status_upper = (doc.institutional_status or "").upper()
    doc_type_upper = (doc.doc_type or "").upper()
    blob = f"{doc.canonical_title} {doc.excerpt}".lower()

    if "SPECULATIVE" in status_upper or any(w in blob for w in ("rumor", "unconfirmed", "speculation")):
        return "SPECULATIVE"
    if "PREPRINT" in status_upper or doc_type_upper == "PREPRINT" or "PROTOTYPE" in status_upper or "TESTING" in status_upper:
        return "EXPERIMENTAL"
    if any(w in status_upper for w in ("PROPOSED", "INTRODUCED", "COMMITTEE", "ANNOUNCED", "IN_DEVELOPMENT")):
        return "PROPOSED"
    if question.category_code == "H" and "PEER_REVIEWED" not in status_upper:
        return "EXPERIMENTAL"
    return "CONFIRMED"


def score_candidate(
    doc: NormalizedDocument,
    question: MonitoringQuestionDef,
    match_score: float,
    change_type: str,
    now_utc: datetime,
) -> int:
    """
    Transparent 5-axis scoring (0..100):
    Recency + Significance + Relevance + Evidence + Novelty.
    """
    # 1. Recency (0..20)
    if doc.published_at:
        age_hours = max(0.0, (now_utc - doc.published_at).total_seconds() / 3600.0)
        recency = 20 if age_hours <= 24 else (16 if age_hours <= 72 else (11 if age_hours <= 168 else 6))
    else:
        recency = 12

    # 2. Evidence quality (0..25): primary gov/stat/academic beats secondary wire
    evidence_map = {
        "us_congress_gov": 25,
        "us_federal_register": 25,
        "cn_state_council": 23,
        "global_institutions_economy": 24,
        "wb_open_data_v2": 24,
        "academic_openalex_api": 24,
        "science_arxiv_api": 21,
        "tech_official_research_feeds": 21,
        "id_institutions_wire": 20,
    }
    evidence = evidence_map.get(doc.source_id, 18)

    # 3. Significance (0..25)
    sig_keywords = (
        "enacted", "final rule", "executive order", "interest rate", "apbn", "danantara",
        "politburo", "state council", "discovery", "breakthrough", "clinical trial",
        "semiconductor", "billion", "nuclear", "antitrust", "federal reserve", "pboc",
    )
    blob = f"{doc.canonical_title} {doc.excerpt}".lower()
    sig_hits = sum(1 for k in sig_keywords if k in blob)
    significance = min(25, 13 + sig_hits * 3)

    # 4. Relevance (0..15)
    relevance = min(15, int(7 + match_score * 2.0))

    # 5. Novelty / change type (0..15)
    novelty = 15 if change_type in {"NEW_DEVELOPMENT", "STATUS_CHANGE", "TECHNICAL_MILESTONE"} else 9

    return min(100, recency + evidence + significance + relevance + novelty)


def _detect_company(doc: NormalizedDocument) -> str:
    blob = f"{doc.institution_name} {doc.canonical_title} {doc.excerpt}".lower()
    for comp in MONITORED_TECH_COMPANIES:
        if comp.lower() in blob:
            return comp
    return doc.institution_name[:100]


def _extract_event_and_published_dates(doc: NormalizedDocument, fallback_date: date) -> tuple[date, date]:
    pub_date = doc.published_at.date() if doc.published_at else fallback_date
    # Event date defaults to publication date unless an earlier historical date is explicitly parsed
    event_date = pub_date
    return event_date, pub_date


def _status_labels(epistemic: str, raw_status: str) -> tuple[str, str]:
    labels = {
        "CONFIRMED": ("Terkonfirmasi", "Confirmed"),
        "PROPOSED": ("Diusulkan / Dalam Proses", "Proposed / In Process"),
        "EXPERIMENTAL": ("Eksperimental / Pracetak", "Experimental / Preprint"),
        "SPECULATIVE": ("Spekulatif / Belum Terverifikasi", "Speculative / Unverified"),
    }
    id_base, en_base = labels.get(epistemic, ("Terkonfirmasi", "Confirmed"))
    if raw_status and raw_status.upper() not in VALID_EPISTEMIC_STATUSES:
        clean_raw = raw_status.replace("_", " ").title()[:80]
        return f"{id_base} · {clean_raw}", f"{en_base} · {clean_raw}"
    return id_base, en_base


def _build_bilingual_dossier_texts(
    doc: NormalizedDocument,
    q: MonitoringQuestionDef,
    change_type: str,
    previous_status: str,
    current_status: str,
    epistemic: str,
) -> dict[str, str]:
    excerpt = (doc.excerpt or doc.canonical_title).strip()
    inst = doc.institution_name.strip()
    status_id, status_en = _status_labels(epistemic, current_status)

    what_happened_id = (
        f"{inst} merilis perkembangan terbaru terkait \"{doc.canonical_title}\". {excerpt}"
    )
    what_happened_en = (
        f"{inst} published a new development regarding \"{doc.canonical_title}\". {excerpt}"
    )

    if change_type == "STATUS_CHANGE":
        what_changed_id = (
            f"Terjadi perubahan status dari tahap sebelumnya ({previous_status}) menjadi {current_status}."
        )
        what_changed_en = (
            f"Status transitioned from the previous state ({previous_status}) to {current_status}."
        )
    elif change_type == "TECHNICAL_MILESTONE":
        what_changed_id = (
            f"Tercatat tonggak teknis baru ({current_status}) dibandingkan catatan pemantauan sebelumnya."
        )
        what_changed_en = (
            f"A new technical milestone ({current_status}) was recorded compared with prior monitoring."
        )
    else:
        what_changed_id = (
            f"Perkembangan baru tercatat dalam pemantauan {q.code} ({q.category_id}) dengan status {status_id}."
        )
        what_changed_en = (
            f"New material development logged under {q.code} ({q.category_en}) with status {status_en}."
        )

    why_matters_id = (
        f"Perkembangan ini menjawab pertanyaan permanen {q.code} (\"{q.question_id}\") dan berpotensi "
        f"mengubah insentif kelembagaan, alokasi sumber daya, atau arah riset pada sektor terkait."
    )
    why_matters_en = (
        f"This development directly addresses permanent question {q.code} (\"{q.question_en}\") and may "
        f"reshape institutional incentives, capital allocation, or scientific/technical trajectory."
    )

    mechanism_id = (
        f"Melalui dokumen primer yang diterbitkan oleh {inst}, keputusan atau temuan ini bekerja melalui "
        f"jalur kewenangan formal dan perubahan biaya/insentif bagi pelaku yang terdampak. "
        f"Evaluasi lanjutan perlu membedakan klaim pengumuman awal dari bukti implementasi nyata."
    )
    mechanism_en = (
        f"Through primary documentation issued by {inst}, this action or finding operates via formal "
        f"institutional channels and shifting incentives for affected actors. Ongoing tracking separates "
        f"initial announcements from verified implementation outcomes."
    )

    return {
        "headline_id": doc.canonical_title[:350],
        "headline_en": doc.canonical_title[:350],
        "what_happened_id": what_happened_id,
        "what_happened_en": what_happened_en,
        "what_changed_id": what_changed_id,
        "what_changed_en": what_changed_en,
        "why_it_matters_id": why_matters_id,
        "why_it_matters_en": why_matters_en,
        "mechanism_id": mechanism_id,
        "mechanism_en": mechanism_en,
        "status_label_id": status_id,
        "status_label_en": status_en,
    }


def validate_v2_briefing_item(item: BriefingItem) -> list[str]:
    """Hard-Fail QA Gate for V2 Briefing Items."""
    reasons: list[str] = []
    if not item.source_url.startswith(("http://", "https://")):
        reasons.append("Missing valid primary source URL.")
    if item.epistemic_status not in VALID_EPISTEMIC_STATUSES:
        reasons.append(f"Invalid epistemic status: {item.epistemic_status}")
    if item.published_date is None or item.event_date is None:
        reasons.append("Both event_date and published_date are required.")
    if len(item.what_happened_id.strip()) < 20 or len(item.what_happened_en.strip()) < 20:
        reasons.append("Bilingual explanation too short.")
    return reasons


async def run_v2_intelligence_cycle(
    session: AsyncSession,
    cycle_label: str = "06:00",
    adapters: list[SourceAdapter] | None = None,
    limit_per_adapter: int = 4,
    max_daily_items: int = 15,
    min_score_threshold: int = 58,
) -> dict[str, Any]:
    """
    Master Prompt V2 Persistent Pipeline:
    1. Ensures all 150 permanent monitoring questions are seeded.
    2. Collects documents across isolated primary adapters.
    3. Detects changes against historical Event records (suppresses unchanged duplicates).
    4. Maps each material update to the best permanent question among Q001..Q150.
    5. Classifies into MUST_KNOW (top 3-5 -> WORLD_TODAY), WORTH_UNDERSTANDING, RESEARCH_LATER.
    6. Persists dedicated ScientificPaper & CompanyProject trackers + finite BriefingItems (0..15).
    """
    await ensure_150_questions_seeded(session)

    tz = ZoneInfo(settings.tz)
    now_wib = datetime.now(tz)
    now_utc = SourceAdapter.utc_now()
    active_adapters = adapters if adapters is not None else default_v2_adapters()

    edition_id = _short_id("edv2", f"{now_wib.date().isoformat()}|{cycle_label}|{now_wib.timestamp()}")
    edition = Edition(
        id=edition_id,
        edition_date=now_wib.date(),
        cycle_wib=f"{cycle_label} WIB",
        orientation_id="Saringan intelijen personal dari 150 pertanyaan riset permanen: hanya perubahan material hari ini.",
        orientation_en="Personal world intelligence filtered from 150 permanent research questions: material updates only.",
        estimated_read_minutes=8,
        unchanged_suppressed_count=0,
        published_at=now_wib,
    )
    session.add(edition)
    await session.flush()

    suppressed_duplicates = 0
    candidates: list[ScoredCandidate] = []
    adapter_status: dict[str, Any] = {}

    for adapter in active_adapters:
        if await session.get(Source, adapter.source_id) is None:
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

        try:
            docs = await adapter.fetch_recent(limit=limit_per_adapter)
            adapter_status[adapter.source_id] = {"status": "ok", "documents": len(docs)}
        except Exception as exc:  # noqa: BLE001
            adapter_status[adapter.source_id] = {"status": "error", "error": str(exc), "documents": 0}
            logger.warning("V2 Adapter %s failed cleanly: %s", adapter.source_id, exc)
            continue

        cat_hint = SOURCE_CATEGORY_HINTS.get(adapter.source_id)
        for doc in docs:
            # Upsert Document with revision tracking
            existing_doc = (
                await session.execute(select(Document).where(Document.url == doc.url))
            ).scalar_one_or_none()
            if existing_doc is None:
                session.add(
                    Document(
                        id=_short_id("doc", doc.url),
                        source_id=doc.source_id,
                        url=doc.url,
                        canonical_title=doc.canonical_title,
                        original_language=doc.original_language,
                        doc_type=doc.doc_type,
                        published_at=doc.published_at,
                        retrieved_at=doc.retrieved_at,
                        content_hash_sha256=doc.content_hash_sha256,
                        raw_excerpt=doc.excerpt,
                        revision_number=1,
                    )
                )
            elif existing_doc.content_hash_sha256 != doc.content_hash_sha256:
                existing_doc.content_hash_sha256 = doc.content_hash_sha256
                existing_doc.raw_excerpt = doc.excerpt
                existing_doc.retrieved_at = doc.retrieved_at
                existing_doc.revision_number += 1
            await session.flush()

            # Map to best permanent question (Q001..Q150)
            q_def, match_score = match_best_question(
                f"{doc.canonical_title} {doc.excerpt} {doc.institution_name}",
                category_hint=cat_hint,
            )

            # Change Detection against historical Event store
            slug = _short_id("v2evt", f"{doc.source_id}|{doc.url}")
            current_status = doc.institutional_status or doc.doc_type
            new_fp = compute_event_fingerprint(
                pillar=q_def.code,
                institution=doc.institution_name,
                institutional_status=current_status,
                doc_hashes=[doc.content_hash_sha256],
            )
            existing_evt = (
                await session.execute(select(Event).where(Event.canonical_slug == slug))
            ).scalar_one_or_none()

            if existing_evt is not None:
                existing_evt.latest_retrieved_at = now_wib
                if not should_republish_event(existing_evt.status_fingerprint, new_fp):
                    suppressed_duplicates += 1
                    continue
                previous_status = existing_evt.pillar
                existing_evt.status_fingerprint = new_fp
                existing_evt.last_material_change_at = now_wib
                event_row = existing_evt
                change_type = "TECHNICAL_MILESTONE" if q_def.category_code == "G" else "STATUS_CHANGE"
            else:
                previous_status = "UNTRACKED"
                event_row = Event(
                    id=_short_id("ev2", f"{slug}|{now_wib.timestamp()}"),
                    canonical_slug=slug,
                    pillar=q_def.code,
                    status_fingerprint=new_fp,
                    first_published_at=now_wib,
                    last_material_change_at=now_wib,
                    latest_retrieved_at=now_wib,
                )
                session.add(event_row)
                await session.flush()
                change_type = "NEW_EVIDENCE" if q_def.category_code == "H" else "NEW_DEVELOPMENT"

            epistemic = infer_epistemic_status(doc, q_def)
            score = score_candidate(doc, q_def, match_score, change_type, now_utc)
            if score < min_score_threshold:
                continue

            candidates.append(
                ScoredCandidate(
                    doc=doc,
                    question=q_def,
                    event_row=event_row,
                    change_type=change_type,
                    previous_status=previous_status,
                    current_status=current_status,
                    epistemic_status=epistemic,
                    score=score,
                    editorial_tier="WORTH_UNDERSTANDING",
                    home_section=q_def.default_section,
                )
            )

    # Sort independently by relevance/significance score (never forcing fixed quotas)
    candidates.sort(key=lambda c: c.score, reverse=True)
    selected = candidates[:max_daily_items]

    # Assign 3 editorial tiers: top 3-5 MUST_KNOW -> WORLD_TODAY, academic/lower -> RESEARCH_LATER
    must_know_cap = min(5, max(3, len(selected) // 3)) if len(selected) >= 3 else len(selected)
    published_items = 0
    quarantined_items = 0

    for idx, cand in enumerate(selected):
        if idx < must_know_cap and cand.epistemic_status != "SPECULATIVE":
            cand.editorial_tier = "MUST_KNOW"
            cand.home_section = "WORLD_TODAY"
        elif cand.question.category_code == "J":
            cand.editorial_tier = "RESEARCH_LATER"
            cand.home_section = "RESEARCH_DESK"
        elif cand.change_type in {"STATUS_CHANGE", "FOLLOW_UP"} and cand.epistemic_status == "PROPOSED":
            cand.editorial_tier = "WORTH_UNDERSTANDING"
            cand.home_section = "STILL_DEVELOPING"
        else:
            cand.editorial_tier = "WORTH_UNDERSTANDING"
            cand.home_section = cand.question.default_section

        event_date, pub_date = _extract_event_and_published_dates(cand.doc, now_wib.date())

        # Record EventTimelineEntry for persistent historical memory
        session.add(
            EventTimelineEntry(
                id=_short_id("tl", f"{edition_id}|{cand.event_row.id}|{idx}"),
                event_id=cand.event_row.id,
                question_code=cand.question.code,
                previous_status=cand.previous_status[:115],
                current_status=cand.current_status[:115],
                change_type=cand.change_type,
                event_date=event_date,
                published_date=pub_date,
                source_url=cand.doc.url,
                recorded_at=now_wib,
            )
        )

        # Optional domain trackers: ScientificPaper (Cat H/J) or CompanyProject (Cat G)
        sci_id: str | None = None
        proj_id: str | None = None

        if cand.question.category_code == "H" or cand.doc.doc_type in {"PREPRINT", "PEER_REVIEWED_PAPER"}:
            is_pr = "PEER_REVIEWED" in (cand.doc.institutional_status or "").upper()
            verification = "PEER_REVIEWED" if is_pr else "PREPRINT"
            sci_id = _short_id("sci", cand.doc.url)
            if await session.get(ScientificPaper, sci_id) is None:
                session.add(
                    ScientificPaper(
                        id=sci_id,
                        title=cand.doc.canonical_title[:390],
                        authors=cand.doc.institution_name[:390],
                        institution_lab=cand.doc.institution_name[:250],
                        published_date=pub_date,
                        methodology_id=f"Dipublikasikan melalui {cand.doc.institution_name}; rincian metodologi tersedia pada makalah sumber asli.",
                        methodology_en=f"Published via {cand.doc.institution_name}; full experimental or analytical methodology is documented in the original paper.",
                        evidence_summary_id=cand.doc.excerpt[:650] or cand.doc.canonical_title,
                        evidence_summary_en=cand.doc.excerpt[:650] or cand.doc.canonical_title,
                        is_peer_reviewed=is_pr,
                        is_replicated=False,
                        verification_tier=verification,
                        limitations_id="Belum ada replikasi independen yang tercatat; perlakukan temuan sesuai tingkat verifikasinya.",
                        limitations_en="No independent replication recorded yet; interpret findings strictly within their verification tier.",
                        implications_id="Berpotensi memperluas pemahaman ilmiah dasar atau membuka jalur aplikasi riset lanjutan.",
                        implications_en="May advance fundamental scientific understanding or unlock downstream research applications.",
                        paper_url=cand.doc.url,
                        doi_or_arxiv_id=cand.doc.url.rsplit("/", 1)[-1][:110],
                    )
                )

        if cand.question.category_code == "G":
            company = _detect_company(cand.doc)
            stage = classify_tech_project_stage(cand.doc.canonical_title, cand.doc.excerpt)
            proj_id = _short_id("prj", f"{company}|{cand.doc.canonical_title[:80]}")
            existing_proj = await session.get(CompanyProject, proj_id)
            if existing_proj is None:
                session.add(
                    CompanyProject(
                        id=proj_id,
                        company_name=company,
                        project_name=cand.doc.canonical_title[:230],
                        intended_purpose_id=cand.doc.excerpt[:500] or cand.doc.canonical_title,
                        intended_purpose_en=cand.doc.excerpt[:500] or cand.doc.canonical_title,
                        stage=stage,
                        previous_stage=None,
                        technical_novelty_id="Diungkap melalui publikasi riset/rekayasa resmi perusahaan terkait.",
                        technical_novelty_en="Disclosed via the company's official engineering or research publication.",
                        infrastructure_or_capex="Membutuhkan kapasitas komputasi, R&D, atau manufaktur terkait sesuai skala proyek.",
                        commercial_application_id="Aplikasi potensial pada infrastruktur AI, komputasi, atau produk komersial.",
                        commercial_application_en="Potential deployment across AI infrastructure, computing platforms, or commercial products.",
                        competitive_implications_id=f"Memengaruhi posisi kompetitif {company} pada rantai nilai teknologi global.",
                        competitive_implications_en=f"Affects {company}'s competitive positioning across the global technology value chain.",
                        claim_vs_evidence_id="Sumber berasal dari pengumuman resmi perusahaan; perlakukan sebagai klaim pihak berkepentingan hingga ada validasi independen.",
                        claim_vs_evidence_en="Source is an official company disclosure; treat as an interested-party claim until independently validated.",
                        evidence_url=cand.doc.url,
                        updated_at=now_wib,
                    )
                )
            elif existing_proj.stage != stage:
                existing_proj.previous_stage = existing_proj.stage
                existing_proj.stage = stage
                existing_proj.updated_at = now_wib

        texts = _build_bilingual_dossier_texts(
            cand.doc,
            cand.question,
            cand.change_type,
            cand.previous_status,
            cand.current_status,
            cand.epistemic_status,
        )
        item = BriefingItem(
            id=_short_id("bi", f"{edition_id}|{cand.doc.url}|{idx}"),
            edition_id=edition_id,
            question_code=cand.question.code,
            event_id=cand.event_row.id,
            home_section=cand.home_section,
            editorial_tier=cand.editorial_tier,
            epistemic_status=cand.epistemic_status,
            change_type=cand.change_type,
            headline_id=texts["headline_id"],
            headline_en=texts["headline_en"],
            what_happened_id=texts["what_happened_id"],
            what_happened_en=texts["what_happened_en"],
            what_changed_id=texts["what_changed_id"],
            what_changed_en=texts["what_changed_en"],
            why_it_matters_id=texts["why_it_matters_id"],
            why_it_matters_en=texts["why_it_matters_en"],
            mechanism_id=texts["mechanism_id"],
            mechanism_en=texts["mechanism_en"],
            actors_json=json.dumps([cand.doc.institution_name], ensure_ascii=False),
            source_name=cand.doc.institution_name[:190],
            source_url=cand.doc.url,
            event_date=event_date,
            published_date=pub_date,
            status_label_id=texts["status_label_id"],
            status_label_en=texts["status_label_en"],
            relevance_score=cand.score,
            qa_status="PUBLISHED",
            scientific_paper_id=sci_id,
            company_project_id=proj_id,
        )
        qa_errors = validate_v2_briefing_item(item)
        if qa_errors:
            item.qa_status = "QUARANTINED"
            quarantined_items += 1
        else:
            published_items += 1

        session.add(item)

        # Update MonitoringQuestion memory
        mq_row = await session.get(MonitoringQuestion, cand.question.code)
        if mq_row is not None and item.qa_status == "PUBLISHED":
            mq_row.last_material_change_at = now_wib
            mq_row.last_change_hash = cand.doc.content_hash_sha256
            mq_row.last_status_summary_id = texts["what_changed_id"][:400]
            mq_row.last_status_summary_en = texts["what_changed_en"][:400]

    edition.unchanged_suppressed_count = suppressed_duplicates
    edition.estimated_read_minutes = max(3, min(25, published_items * 2))
    await session.commit()

    return {
        "edition_id": edition_id,
        "monitored_questions": 150,
        "selected_items": published_items,
        "quarantined_items": quarantined_items,
        "suppressed_duplicates": suppressed_duplicates,
        "quiet_day": published_items == 0,
        "adapters": adapter_status,
    }
