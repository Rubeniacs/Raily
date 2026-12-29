from __future__ import annotations

import asyncio
import logging
from datetime import datetime
from zoneinfo import ZoneInfo

from apscheduler.schedulers.asyncio import AsyncIOScheduler
from apscheduler.triggers.cron import CronTrigger

from app.adapters.china_official import ChinaOfficialAdapter
from app.adapters.congress import CongressGovAdapter
from app.adapters.federal_register import FederalRegisterAdapter
from app.adapters.indonesia_worldbank import IndonesiaOfficialAdapter, WorldBankMacroAdapter
from app.config import settings

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(name)s: %(message)s")
logger = logging.getLogger("raily.scheduler")


async def run_edition_cycle(cycle_label: str) -> dict[str, int | str]:
    """
    Executes one 8-hour institutional retrieval cycle (06:00, 14:00, or 22:00 Asia/Jakarta).
    Handles individual adapter outages cleanly with isolation so one failing source never halts publication.
    """
    tz = ZoneInfo(settings.tz)
    started_at = datetime.now(tz)
    logger.info("Starting Raily %s WIB edition cycle at %s", cycle_label, started_at.isoformat())

    adapters = [
        CongressGovAdapter(),
        FederalRegisterAdapter(),
        ChinaOfficialAdapter(),
        IndonesiaOfficialAdapter(),
        WorldBankMacroAdapter(),
    ]

    summary: dict[str, int | str] = {"cycle": cycle_label, "started_at": started_at.isoformat()}
    for adapter in adapters:
        try:
            docs = await adapter.fetch_recent(limit=8)
            summary[adapter.source_id] = len(docs)
            logger.info("Adapter %s retrieved %d normalized documents", adapter.source_id, len(docs))
        except Exception as exc:  # noqa: BLE001
            summary[adapter.source_id] = f"ERROR: {exc}"
            logger.warning("Adapter %s failed cleanly (isolated): %s", adapter.source_id, exc)

    logger.info("Completed Raily %s WIB cycle: %s", cycle_label, summary)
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
