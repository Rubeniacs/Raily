from __future__ import annotations

from app.adapters.base import SourceAdapter
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory


class IndonesiaOfficialAdapter(SourceAdapter):
    """
    Indonesia institutional monitoring adapter (Section 8):
    DPR RI, Kemenkeu, Bank Indonesia, BPS, and credible Bahasa Indonesia policy journalism.
    """

    source_id = "id_institutions_wire"
    source_name = "Indonesia Official Institutions & Policy Wire"
    category = SourceCategory.OFFICIAL_INSTITUTION
    country_code = "ID"
    base_url = "https://www.bi.go.id"

    async def fetch_recent(self, limit: int = 10) -> list[NormalizedDocument]:
        payload = await self.safe_get_json(
            "https://api.gdeltproject.org/api/v2/doc/doc",
            params={
                "query": '(APBN OR "Bank Indonesia" OR DPR OR Kemenkeu OR BPS OR inflasi) sourcelang:indonesian',
                "mode": "ArtList",
                "maxrecords": limit,
                "sort": "DateDesc",
                "format": "json",
            },
        )
        if not isinstance(payload, dict):
            return []

        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        for item in payload.get("articles", []):
            if not isinstance(item, dict):
                continue
            url = str(item.get("url", "")).strip()
            title = str(item.get("title", "")).strip()
            if not url.startswith("https://") or len(title) < 12:
                continue
            domain = str(item.get("domain", "indonesia")).strip()
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=url,
                    canonical_title=title,
                    original_language="id",
                    doc_type="POLICY_REPORT",
                    institution_name=f"Indonesia Policy Wire ({domain})",
                    published_at=None,
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{url}|{title}"),
                    excerpt=title,
                    epistemic_default=EpistemicClass.VERIFIED_FACT,
                    institutional_status="PUBLISHED",
                )
            )
        return docs


class WorldBankMacroAdapter(SourceAdapter):
    """
    Keyless International Economics adapter (Section 9) via World Bank Open Data API v2.
    """

    source_id = "wb_open_data_v2"
    source_name = "World Bank Open Data API v2"
    category = SourceCategory.STATISTICAL_DB
    country_code = "INTL"
    base_url = "https://api.worldbank.org/v2"

    INDICATORS = {
        "FP.CPI.TOTL.ZG": "Indonesia Annual CPI Inflation (% YoY)",
        "NY.GDP.MKTP.KD.ZG": "Indonesia Real GDP Growth (% YoY)",
        "FI.RES.TOTL.CD": "Indonesia Total Foreign Reserves (USD)",
    }

    async def fetch_recent(self, limit: int = 5) -> list[NormalizedDocument]:
        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        for code, label in self.INDICATORS.items():
            url = f"{self.base_url}/country/IDN/indicator/{code}?format=json&per_page={limit}"
            data = await self.safe_get_json(url)
            if not isinstance(data, list) or len(data) < 2 or not isinstance(data[1], list):
                continue
            valid_rows = [r for r in data[1] if isinstance(r, dict) and r.get("value") is not None]
            if not valid_rows:
                continue
            latest = valid_rows[0]
            excerpt = f"{label}: {latest['value']} ({latest['date']})"
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=f"https://data.worldbank.org/indicator/{code}?locations=ID",
                    canonical_title=label,
                    original_language="en",
                    doc_type="STATISTICAL_SERIES",
                    institution_name="World Bank",
                    published_at=None,
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(excerpt),
                    excerpt=excerpt,
                    epistemic_default=EpistemicClass.STATISTICAL_DATA,
                    institutional_status=f"LATEST_{latest['date']}",
                )
            )
        return docs
