from __future__ import annotations

from datetime import datetime, timezone

from app.adapters.base import SourceAdapter
from app.config import settings
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory

ENACTED_MARKERS = ("became public law", "signed by president", "public law no.")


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

    async def fetch_recent(self, limit: int = 10) -> list[NormalizedDocument]:
        if not settings.congress_gov_api_key:
            # Fail transparently rather than fabricating legislative developments
            return []

        payload = await self.safe_get_json(
            f"{self.base_url}/bill",
            params={"format": "json", "limit": limit, "api_key": settings.congress_gov_api_key},
        )
        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        for bill in payload.get("bills", []):
            bill_type = str(bill.get("type", "")).upper()
            number = str(bill.get("number", ""))
            congress = str(bill.get("congress", ""))
            title = str(bill.get("title", "")).strip()
            latest_action = bill.get("latestAction") or {}
            action_text = str(latest_action.get("text", "")).strip()
            action_date_raw = latest_action.get("actionDate")
            published_at = (
                datetime.fromisoformat(action_date_raw).replace(tzinfo=timezone.utc)
                if action_date_raw
                else None
            )
            url = f"https://www.congress.gov/bill/{congress}th-congress/{bill_type.lower()}-bill/{number}"
            excerpt = f"{bill_type} {number} ({congress}th Congress) — Latest Action: {action_text}"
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
