from __future__ import annotations

import email.utils
import re
import xml.etree.ElementTree as ET
from datetime import datetime, timezone

from app.adapters.base import SourceAdapter
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory


def _clean_text(raw: str | None) -> str:
    if not raw:
        return ""
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", " ", raw)).strip()


class GlobalInstitutionsEconomyAdapter(SourceAdapter):
    """
    Monitors primary institutional economic feeds: Federal Reserve press releases,
    Bank for International Settlements (BIS) publications, IMF news, and WTO news.
    """

    source_id = "global_institutions_economy"
    source_name = "Global Financial & Monetary Institutions"
    category = SourceCategory.OFFICIAL_INSTITUTION
    country_code = "GLOBAL"
    base_url = "https://www.bis.org/"

    FEEDS: tuple[tuple[str, str, str], ...] = (
        ("Federal Reserve", "https://www.federalreserve.gov/feeds/press_monetary.xml", "MONETARY_RELEASE"),
        ("Bank for International Settlements", "https://www.bis.org/doclist/bis_fsi_publs.rss", "INSTITUTIONAL_REPORT"),
        ("World Trade Organization", "https://www.wto.org/library/rss/latest_news_e.xml", "TRADE_POLICY"),
        ("International Monetary Fund", "https://www.imf.org/en/News/rss?language=eng", "MACRO_POLICY"),
    )

    async def fetch_recent(self, limit: int = 8) -> list[NormalizedDocument]:
        docs: list[NormalizedDocument] = []
        per_feed = max(1, min(2, limit))
        for inst_name, url, doc_type in self.FEEDS:
            if len(docs) >= limit:
                break
            try:
                xml_text = await self.safe_get_text(url)
                docs.extend(self.parse_rss(inst_name, doc_type, xml_text, limit=per_feed))
            except Exception:  # noqa: BLE001
                continue
        return docs[:limit]

    def parse_rss(
        self,
        institution_name: str,
        doc_type: str,
        xml_text: str,
        limit: int = 2,
    ) -> list[NormalizedDocument]:
        root = ET.fromstring(xml_text)
        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        for item in root.findall(".//item")[:limit]:
            title = _clean_text(item.findtext("title"))
            link = _clean_text(item.findtext("link"))
            desc = _clean_text(item.findtext("description"))
            pub_raw = _clean_text(item.findtext("pubDate"))
            if not title or not link.startswith("http"):
                continue
            pub_dt = self._parse_date(pub_raw)
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=link.replace("http://", "https://"),
                    canonical_title=title[:480],
                    original_language="en",
                    doc_type=doc_type,
                    institution_name=institution_name,
                    published_at=pub_dt,
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{institution_name}|{link}|{title}"),
                    excerpt=desc[:700] or f"Official publication from {institution_name}.",
                    epistemic_default=EpistemicClass.OFFICIAL_STATEMENT,
                    institutional_status="CONFIRMED",
                )
            )
        return docs

    def _parse_date(self, raw: str) -> datetime | None:
        if not raw:
            return None
        iso = self.parse_iso_datetime(raw)
        if iso:
            return iso
        try:
            dt = email.utils.parsedate_to_datetime(raw)
            return dt.replace(tzinfo=timezone.utc) if dt.tzinfo is None else dt.astimezone(timezone.utc)
        except (TypeError, ValueError):
            return None
