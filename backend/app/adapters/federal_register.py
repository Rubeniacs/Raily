from __future__ import annotations

from app.adapters.base import SourceAdapter
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory


class FederalRegisterAdapter(SourceAdapter):
    """
    Keyless official White House & Federal Agency adapter via federalregister.gov/api/v1 (Section 5).
    Distinguishes Presidential Documents (Executive Orders), Proposed Rules, and Final Rules.
    """

    source_id = "us_federal_register"
    source_name = "Federal Register (NARA)"
    category = SourceCategory.PRIMARY_GOV
    country_code = "US"
    base_url = "https://www.federalregister.gov/api/v1"

    @staticmethod
    def map_regulatory_stage(doc_type: str) -> str:
        t = (doc_type or "").lower()
        if "presidential" in t:
            return "EXECUTIVE_ORDER_OR_DIRECTIVE"
        if "proposed" in t:
            return "PROPOSED_RULE_NOT_FINAL"
        if "rule" in t:
            return "FINAL_RULE"
        return "AGENCY_NOTICE"

    async def fetch_recent(self, limit: int = 10) -> list[NormalizedDocument]:
        payload = await self.safe_get_json(
            f"{self.base_url}/documents.json",
            params={"per_page": limit, "order": "newest"},
        )
        if not isinstance(payload, dict):
            return []

        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        for item in payload.get("results", []):
            if not isinstance(item, dict):
                continue
            html_url = str(item.get("html_url", "")).strip()
            title = str(item.get("title", "")).strip()
            if not html_url.startswith("https://") or not title:
                continue
            raw_type = str(item.get("type", "Notice"))
            pub_date = item.get("publication_date")
            published_at = self.parse_iso_datetime(str(pub_date) if pub_date else None)
            agencies = ", ".join(
                a.get("name", "")
                for a in (item.get("agencies") or [])
                if isinstance(a, dict) and a.get("name")
            )
            abstract = str(item.get("abstract") or "").strip()
            stage = self.map_regulatory_stage(raw_type)
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=html_url,
                    canonical_title=title,
                    original_language="en",
                    doc_type=stage,
                    institution_name=agencies or "White House / Federal Agency",
                    published_at=published_at,
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{html_url}|{raw_type}|{abstract}"),
                    excerpt=abstract[:600],
                    epistemic_default=EpistemicClass.VERIFIED_FACT,
                    institutional_status=stage,
                )
            )
        return docs
