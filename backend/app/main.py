from __future__ import annotations

import asyncio
import secrets
from datetime import datetime
from typing import Any
from zoneinfo import ZoneInfo

from fastapi import Depends, FastAPI, Header, HTTPException, status

from app.adapters.china_official import ChinaOfficialAdapter
from app.adapters.congress import CongressGovAdapter
from app.adapters.federal_register import FederalRegisterAdapter
from app.adapters.indonesia_worldbank import IndonesiaOfficialAdapter, WorldBankMacroAdapter
from app.adapters.us_states import US_STATE_REGIONS
from app.config import settings

app = FastAPI(
    title="Raily Editorial Intelligence API",
    version="0.3.0",
    description="Backend API for Raily's 8-hour institutional research, provenance registry, and grounded Indonesian editorial editions.",
)


def verify_client_token(authorization: str | None = Header(default=None)) -> None:
    """Optional Bearer auth enforced automatically whenever RAILY_API_TOKEN is configured."""
    if not settings.raily_api_token:
        return
    expected = f"Bearer {settings.raily_api_token}"
    if not authorization or not secrets.compare_digest(authorization, expected):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or missing Raily client Bearer token.",
        )


@app.get("/healthz")
async def healthz() -> dict[str, Any]:
    now_wib = datetime.now(ZoneInfo(settings.tz))
    return {
        "status": "ok",
        "service": "raily-backend",
        "timezone": settings.tz,
        "server_time_wib": now_wib.isoformat(),
        "scheduled_cycles_wib": settings.edition_cycles_wib,
        "llm_provider": settings.llm_provider,
        "llm_configured": bool(settings.llm_api_key),
    }


@app.get("/v1/sources/registry", dependencies=[Depends(verify_client_token)])
async def sources_registry() -> dict[str, Any]:
    adapters = [
        CongressGovAdapter(),
        FederalRegisterAdapter(),
        ChinaOfficialAdapter(),
        IndonesiaOfficialAdapter(),
        WorldBankMacroAdapter(),
    ]
    return {
        "sources": [
            {
                "id": a.source_id,
                "name": a.source_name,
                "category": a.category.value,
                "country_code": a.country_code,
                "base_url": a.base_url,
            }
            for a in adapters
        ]
    }


@app.get("/v1/explore/us-states", dependencies=[Depends(verify_client_token)])
async def explore_us_states() -> dict[str, Any]:
    by_region: dict[str, list[str]] = {"NORTHEAST": [], "MIDWEST": [], "SOUTH": [], "WEST": []}
    for code, region in US_STATE_REGIONS.items():
        by_region[region].append(code)
    return {
        "total_states": len(US_STATE_REGIONS),
        "regions": by_region,
    }


@app.get("/v1/editions/latest", dependencies=[Depends(verify_client_token)])
async def latest_live_edition(limit_per_source: int = 4) -> dict[str, Any]:
    """
    Fetches live official & editorial documents in parallel across all registered adapters
    with full fault isolation (one slow source never blocks the live edition).
    """
    now_wib = datetime.now(ZoneInfo(settings.tz))
    safe_limit = max(1, min(limit_per_source, 10))
    adapters = [
        IndonesiaOfficialAdapter(),
        FederalRegisterAdapter(),
        CongressGovAdapter(),
        ChinaOfficialAdapter(),
        WorldBankMacroAdapter(),
    ]

    async def _run_one(adapter: Any) -> tuple[str, list[dict[str, Any]], str | None]:
        try:
            docs = await adapter.fetch_recent(limit=safe_limit)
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
        "edition_mode": "LIVE_ONLINE",
        "retrieved_at_wib": now_wib.isoformat(),
        "total_documents": len(documents),
        "source_status": source_status,
        "documents": documents,
    }
