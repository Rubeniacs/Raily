from __future__ import annotations

import xml.etree.ElementTree as ET

from app.adapters.base import SourceAdapter
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory

CCP_INSTITUTION_KEYWORDS: list[tuple[str, str]] = [
    ("politburo standing committee", "CCP Politburo Standing Committee"),
    ("politburo", "CCP Politburo"),
    ("central committee", "CCP Central Committee"),
    ("national development and reform commission", "National Development and Reform Commission (NDRC)"),
    ("ndrc", "National Development and Reform Commission (NDRC)"),
    ("people's bank of china", "People's Bank of China (PBOC)"),
    ("pboc", "People's Bank of China (PBOC)"),
    ("national people's congress", "National People's Congress (NPC)"),
    ("state council", "State Council of the PRC"),
    ("ministry of finance", "Ministry of Finance (PRC)"),
    ("national bureau of statistics", "National Bureau of Statistics (NBS)"),
]


class ChinaOfficialAdapter(SourceAdapter):
    """
    China & CCP institutional document normalizer (Section 7).
    Explicitly distinguishes Party organs (Politburo, Central Committee) from State Council,
    NPC, and Ministries, and strictly marks official announcements as `OFFICIAL_STATEMENT`
    (never automatically verified empirical fact).
    """

    source_id = "cn_state_council"
    source_name = "State Council & Official Chinese Publications"
    category = SourceCategory.OFFICIAL_INSTITUTION
    country_code = "CN"
    base_url = "https://english.www.gov.cn"

    @staticmethod
    def identify_institution(text: str) -> str:
        lowered = (text or "").lower()
        for keyword, official_name in CCP_INSTITUTION_KEYWORDS:
            if keyword in lowered:
                return official_name
        return "Chinese Government / Party Institution (Unclassified)"

    async def fetch_recent(self, limit: int = 10) -> list[NormalizedDocument]:
        # 100% Open-Source / Open-Data China sources: Global Voices China (CC-BY 3.0) + GDELT DOC 2.0 fallback
        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        try:
            xml_text = await self.safe_get_text("https://globalvoices.org/-/world/east-asia/china/feed/")
            root = ET.fromstring(xml_text)
            for item in root.findall(".//item"):
                if len(docs) >= limit:
                    break
                url = (item.findtext("link") or "").strip()
                title = (item.findtext("title") or "").strip()
                desc = (item.findtext("description") or "").strip()
                if not url.startswith("https://") or len(title) < 12:
                    continue
                institution = self.identify_institution(f"{title} {desc}")
                docs.append(
                    NormalizedDocument(
                        source_id=self.source_id,
                        url=url,
                        canonical_title=title,
                        original_language="en",
                        doc_type="OPEN_SOURCE_REPORT",
                        institution_name=institution,
                        published_at=None,
                        retrieved_at=now,
                        content_hash_sha256=self.sha256_text(f"{url}|{title}"),
                        excerpt=(desc or title)[:500],
                        epistemic_default=EpistemicClass.OFFICIAL_STATEMENT,
                        institutional_status="GLOBAL_VOICES_CC_BY",
                    )
                )
        except Exception:  # noqa: BLE001
            pass

        if len(docs) < limit:
            try:
                payload = await self.safe_get_json(
                    "https://api.gdeltproject.org/api/v2/doc/doc",
                    params={
                        "query": "(domain:gov.cn OR domain:xinhuanet.com OR domain:news.cn) sourcelang:eng",
                        "mode": "ArtList",
                        "maxrecords": limit - len(docs),
                        "sort": "DateDesc",
                        "format": "json",
                    },
                )
                if isinstance(payload, dict):
                    for item in payload.get("articles", []):
                        if not isinstance(item, dict):
                            continue
                        url = str(item.get("url", "")).strip()
                        title = str(item.get("title", "")).strip()
                        if not url.startswith("https://") or len(title) < 12:
                            continue
                        docs.append(
                            NormalizedDocument(
                                source_id=self.source_id,
                                url=url,
                                canonical_title=title,
                                original_language=str(item.get("language", "English")),
                                doc_type="OFFICIAL_ANNOUNCEMENT",
                                institution_name=self.identify_institution(title),
                                published_at=None,
                                retrieved_at=now,
                                content_hash_sha256=self.sha256_text(f"{url}|{title}"),
                                excerpt=title,
                                epistemic_default=EpistemicClass.OFFICIAL_STATEMENT,
                                institutional_status="GDELT_OFFICIAL_RELEASE",
                            )
                        )
            except Exception:  # noqa: BLE001
                pass
        return docs
