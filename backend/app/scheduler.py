from __future__ import annotations

import asyncio
import logging
from datetime import datetime
from typing import Any
from zoneinfo import ZoneInfo

from apscheduler.schedulers.asyncio import AsyncIOScheduler
from apscheduler.triggers.cron import CronTrigger

from app.config import settings
from app.database import AsyncSessionLocal
from app.editorial.pipeline import default_pipeline_adapters, run_and_persist_edition_cycle
from app.editorial.v2_selection_engine import default_v2_adapters, run_v2_intelligence_cycle

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(name)s: %(message)s")
logger = logging.getLogger("raily.scheduler")


async def run_edition_cycle(cycle_label: str) -> dict[str, Any]:
    """
    Executes one 8-hour institutional retrieval, V2 150-question intelligence filtering,
    QA Gate, and PostgreSQL persistence cycle (06:00, 14:00, or 22:00 Asia/Jakarta).
    """
    tz = ZoneInfo(settings.tz)
    started_at = datetime.now(tz)
    logger.info("Starting Raily %s WIB edition cycle at %s", cycle_label, started_at.isoformat())

    try:
        async with AsyncSessionLocal() as session:
            v2_result = await run_v2_intelligence_cycle(
                session=session,
                cycle_label=cycle_label,
                adapters=default_v2_adapters(),
                limit_per_adapter=4,
            )
            legacy_result = await run_and_persist_edition_cycle(
                session=session,
                cycle_label=cycle_label,
                adapters=default_pipeline_adapters(),
                limit_per_adapter=4,
            )
            combined = {"v2_intelligence": v2_result, "legacy_edition": legacy_result}
            logger.info("Persisted Raily %s WIB edition cleanly: %s", cycle_label, combined)
            return combined
    except Exception as exc:  # noqa: BLE001
        logger.warning("Database persistence unavailable during cycle %s (%s); running isolated fetch summary", cycle_label, exc)
        summary: dict[str, Any] = {"cycle": cycle_label, "started_at": started_at.isoformat(), "db_error": str(exc)}
        for adapter in default_pipeline_adapters():
            try:
                docs = await adapter.fetch_recent(limit=5)
                summary[adapter.source_id] = len(docs)
            except Exception as adapter_exc:  # noqa: BLE001
                summary[adapter.source_id] = f"ERROR: {adapter_exc}"
        return summary


async def start_scheduler() -> None:
    tz = ZoneInfo(settings.tz)
    scheduler = AsyncIOScheduler(timezone=tz)

    for hour, minute in settings.cycle_hours:
        label = f"{hour:02d}:{minute:02d}"
        scheduler.add_job(
            run_edition_cycle,
            trigger=CronTrigger(hour=hour, minute=minute, timezone=tz),
            args=[label],
            id=f"raily_edition_{hour:02d}_{minute:02d}",
            replace_existing=True,
            misfire_grace_time=600,
        )
        logger.info("Scheduled Raily edition job at %s %s", label, settings.tz)

    scheduler.start()
    stop_event = asyncio.Event()
    try:
        await stop_event.wait()
    finally:
        scheduler.shutdown(wait=False)


if __name__ == "__main__":
    asyncio.run(start_scheduler())
