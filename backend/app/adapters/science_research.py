from __future__ import annotations

import re
import xml.etree.ElementTree as ET
from datetime import datetime, timezone

from app.adapters.base import SourceAdapter
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory

_ATOM_NS = {"atom": "http://www.w3.org/2005/Atom"}


def _clean_ws(raw: str | None) -> str:
    if not raw:
        return ""
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", " ", raw)).strip()


class ArxivScienceAdapter(SourceAdapter):
    """
    Official arXiv Atom API adapter for fundamental physics, mathematics,
    computer science, astrophysics, and quantitative biology preprints.
    Always explicitly marked as PREPRINT (not yet peer-reviewed).
    """

    source_id = "science_arxiv_api"
    source_name = "arXiv Preprint Repository"
    category = SourceCategory.ACADEMIC
    country_code = "GLOBAL"
    base_url = "https://export.arxiv.org/api/query"

    async def fetch_recent(self, limit: int = 8) -> list[NormalizedDocument]:
        xml_text = await self.safe_get_text(
            self.base_url,
            params={
                "search_query": "cat:physics.gen-ph OR cat:cs.AI OR cat:quant-ph OR cat:q-bio OR cat:astro-ph",
                "sortBy": "submittedDate",
                "sortOrder": "descending",
                "max_results": str(max(1, min(limit, 15))),
            },
        )
        return self.parse_atom(xml_text, limit=limit)

    def parse_atom(self, xml_text: str, limit: int = 8) -> list[NormalizedDocument]:
        root = ET.fromstring(xml_text)
        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        for entry in root.findall("atom:entry", _ATOM_NS)[:limit]:
            title = _clean_ws(entry.findtext("atom:title", default="", namespaces=_ATOM_NS))
            summary = _clean_ws(entry.findtext("atom:summary", default="", namespaces=_ATOM_NS))
            url = _clean_ws(entry.findtext("atom:id", default="", namespaces=_ATOM_NS))
            pub_raw = _clean_ws(entry.findtext("atom:published", default="", namespaces=_ATOM_NS))
            authors = [
                _clean_ws(a.findtext("atom:name", default="", namespaces=_ATOM_NS))
                for a in entry.findall("atom:author", _ATOM_NS)[:4]
            ]
            author_str = ", ".join(a for a in authors if a) or "Research Authors"
            if not title or not url.startswith("http"):
                continue
            url = url.replace("http://", "https://")
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=url,
                    canonical_title=title[:480],
                    original_language="en",
                    doc_type="PREPRINT",
                    institution_name=f"arXiv ({author_str})",
                    published_at=self.parse_iso_datetime(pub_raw),
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{url}|{title}|{summary[:300]}"),
                    excerpt=summary[:700],
                    epistemic_default=EpistemicClass.ACADEMIC_FINDING,
                    institutional_status="PREPRINT — NOT YET PEER-REVIEWED",
                )
            )
        return docs


class OpenAlexAcademicAdapter(SourceAdapter):
    """
    Keyless OpenAlex Works API for peer-reviewed scientific discoveries and
    institutional economics / public finance academic publications.
    """

    source_id = "academic_openalex_api"
    source_name = "OpenAlex Peer-Reviewed Research"
    category = SourceCategory.ACADEMIC
    country_code = "GLOBAL"
    base_url = "https://api.openalex.org/works"

    async def fetch_recent(self, limit: int = 8) -> list[NormalizedDocument]:
        payload = await self.safe_get_json(
            self.base_url,
            params={
                "filter": "is_oa:true,type:article",
                "search": "institutional economics OR fiscal federalism OR semiconductor OR neuroscience OR nuclear fusion",
                "sort": "publication_date:desc",
                "per-page": str(max(1, min(limit, 15))),
            },
        )
        return self.parse_works(payload, limit=limit)

    def parse_works(self, payload: dict, limit: int = 8) -> list[NormalizedDocument]:
        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        for work in (payload.get("results") or [])[:limit]:
            title = _clean_ws(work.get("display_name") or work.get("title"))
            landing = (
                (work.get("primary_location") or {}).get("landing_page_url")
                or work.get("doi")
                or work.get("id")
                or ""
            )
            if not title or not isinstance(landing, str) or not landing.startswith("http"):
                continue
            landing = landing.replace("http://", "https://")
            source_info = (work.get("primary_location") or {}).get("source") or {}
            journal_name = _clean_ws(source_info.get("display_name")) or "Peer-Reviewed Journal"
            authorships = work.get("authorships") or []
            authors = [
                _clean_ws((a.get("author") or {}).get("display_name"))
                for a in authorships[:3]
            ]
            inst_names = [
                _clean_ws(inst.get("display_name"))
                for a in authorships[:2]
                for inst in (a.get("institutions") or [])[:1]
            ]
            inst_label = ", ".join(dict.fromkeys(i for i in inst_names if i)) or journal_name
            pub_date_raw = work.get("publication_date")
            pub_dt = (
                datetime.fromisoformat(f"{pub_date_raw}T00:00:00+00:00").astimezone(timezone.utc)
                if isinstance(pub_date_raw, str) and len(pub_date_raw) >= 10
                else None
            )
            authors_str = ", ".join(a for a in authors if a) or "Academic Researchers"
            excerpt = (
                f"Published in {journal_name} by {authors_str} ({inst_label}). "
                f"Cited-by count: {work.get('cited_by_count', 0)}."
            )
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=landing,
                    canonical_title=title[:480],
                    original_language="en",
                    doc_type="PEER_REVIEWED_PAPER",
                    institution_name=inst_label[:180],
                    published_at=pub_dt,
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{landing}|{title}"),
                    excerpt=excerpt,
                    epistemic_default=EpistemicClass.ACADEMIC_FINDING,
                    institutional_status="PEER_REVIEWED",
                )
            )
        return docs
