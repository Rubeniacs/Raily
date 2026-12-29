from __future__ import annotations

import re
import xml.etree.ElementTree as ET
from html import unescape

from app.adapters.base import SourceAdapter
from app.config import settings
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory

ENACTED_MARKERS = ("became public law", "signed by president", "public law no.")

BILL_TYPE_SLUGS: dict[str, str] = {
    "HR": "house-bill",
    "S": "senate-bill",
    "HRES": "house-resolution",
    "SRES": "senate-resolution",
    "HJRES": "house-joint-resolution",
    "SJRES": "senate-joint-resolution",
    "HCONRES": "house-concurrent-resolution",
    "SCONRES": "senate-concurrent-resolution",
}


class CongressGovAdapter(SourceAdapter):
    """
    Official US Congress adapter via api.congress.gov/v3 (Section 4).
    Tracks true legislative stage and explicitly sets `is_enacted_law` so introduced
    bills are never misreported as enacted statutes.
    """

    source_id = "us_congress_gov"
    source_name = "Congress.gov (Library of Congress)"
    category = SourceCategory.PRIMARY_GOV
    country_code = "US"
    base_url = "https://api.congress.gov/v3"

    @staticmethod
    def classify_enacted_status(latest_action_text: str) -> bool:
        lowered = (latest_action_text or "").lower()
        return any(marker in lowered for marker in ENACTED_MARKERS)

    @staticmethod
    def _ordinal(number_str: str) -> str:
        if not number_str.isdigit():
            return f"{number_str}th"
        n = int(number_str)
        if 11 <= (n % 100) <= 13:
            suffix = "th"
        else:
            suffix = {1: "st", 2: "nd", 3: "rd"}.get(n % 10, "th")
        return f"{n}{suffix}"

    @classmethod
    def build_congress_bill_url(cls, congress: str, bill_type: str, number: str) -> str:
        slug = BILL_TYPE_SLUGS.get(bill_type.upper(), f"{bill_type.lower()}-bill")
        return f"https://www.congress.gov/bill/{cls._ordinal(congress)}-congress/{slug}/{number}"

    async def _fetch_from_official_rss(self, limit: int) -> list[NormalizedDocument]:
        xml_text = await self.safe_get_text("https://www.congress.gov/rss/most-viewed-bills.xml")
        root = ET.fromstring(xml_text)
        desc = root.findtext(".//item/description") or ""
        matches = re.findall(
            r"<a\s+href=['\"](https://www\.congress\.gov/bill/[^'\"]+)['\"]>([^<]+)</a>\s*([^<]*)",
            unescape(desc),
            flags=re.IGNORECASE,
        )
        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        for url, bill_num, rest in matches[:limit]:
            clean_rest = re.sub(r"\s+", " ", rest).strip()
            title = f"{bill_num.strip()} {clean_rest}".strip()
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=url.strip(),
                    canonical_title=title,
                    original_language="en",
                    doc_type="LEGISLATION",
                    institution_name="United States Congress",
                    published_at=None,
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{url}|{title}"),
                    excerpt=f"Most-tracked active bill on Congress.gov: {title}",
                    epistemic_default=EpistemicClass.VERIFIED_FACT,
                    institutional_status="ACTIVE_LEGISLATION_NOT_ENACTED",
                    is_enacted_law=False,
                )
            )
        return docs

    async def fetch_recent(self, limit: int = 10) -> list[NormalizedDocument]:
        if not settings.congress_gov_api_key:
            # Keyless official Congress.gov RSS fallback (zero fabrication)
            return await self._fetch_from_official_rss(limit=limit)

        payload = await self.safe_get_json(
            f"{self.base_url}/bill",
            params={"format": "json", "limit": limit, "api_key": settings.congress_gov_api_key},
        )
        if not isinstance(payload, dict):
            return []

        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        for bill in payload.get("bills", []):
            if not isinstance(bill, dict):
                continue
            bill_type = str(bill.get("type", "")).upper()
            number = str(bill.get("number", "")).strip()
            congress = str(bill.get("congress", "")).strip()
            if not bill_type or not number or not congress:
                continue
            title = str(bill.get("title", "")).strip()
            latest_action = bill.get("latestAction") or {}
            action_text = str(latest_action.get("text", "")).strip() if isinstance(latest_action, dict) else ""
            action_date_raw = latest_action.get("actionDate") if isinstance(latest_action, dict) else None
            published_at = self.parse_iso_datetime(str(action_date_raw) if action_date_raw else None)
            url = self.build_congress_bill_url(congress, bill_type, number)
            excerpt = f"{bill_type} {number} ({self._ordinal(congress)} Congress) — Latest Action: {action_text}"
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=url,
                    canonical_title=title or f"{bill_type} {number}",
                    original_language="en",
                    doc_type="LEGISLATION",
                    institution_name="United States Congress",
                    published_at=published_at,
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{url}|{action_text}|{action_date_raw}"),
                    excerpt=excerpt,
                    epistemic_default=EpistemicClass.VERIFIED_FACT,
                    institutional_status=action_text or "Introduced",
                    is_enacted_law=self.classify_enacted_status(action_text),
                )
            )
        return docs
