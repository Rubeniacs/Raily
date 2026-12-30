from __future__ import annotations

import email.utils
import re
import xml.etree.ElementTree as ET
from datetime import datetime, timezone

from app.adapters.base import SourceAdapter
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory

_ATOM_NS = {"atom": "http://www.w3.org/2005/Atom"}


def _clean_text(raw: str | None) -> str:
    if not raw:
        return ""
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", " ", raw)).strip()


def classify_tech_project_stage(title: str, excerpt: str) -> str:
    """
    Strictly classify technology company projects into V2 lifecycle stages:
    ANNOUNCED | IN_DEVELOPMENT | PROTOTYPE | TESTING | PILOT | COMMERCIAL_RELEASE | SPECULATIVE.
    Never upgrades rumors/speculation into confirmed plans.
    """
    blob = f"{title} {excerpt}".lower()
    if any(k in blob for k in ("rumor", "reportedly", "could build", "speculat", "allegedly", "unconfirmed")):
        return "SPECULATIVE"
    if any(k in blob for k in ("generally available", "shipping now", "commercial release", "now available", "launches globally", "ga release")):
        return "COMMERCIAL_RELEASE"
    if any(k in blob for k in ("pilot program", "pilot deployment", "enterprise pilot", "field trial")):
        return "PILOT"
    if any(k in blob for k in ("beta", "preview", "testing", "benchmark", "evaluation", "red-team")):
        return "TESTING"
    if any(k in blob for k in ("prototype", "demonstration", "demo", "proof of concept", "experimental chip", "lab demonstration")):
        return "PROTOTYPE"
    if any(k in blob for k in ("under development", "building", "construction", "expanding", "roadmap", "r&d")):
        return "IN_DEVELOPMENT"
    return "ANNOUNCED"


class TechCompanyResearchAdapter(SourceAdapter):
    """
    Monitors official public engineering and research feeds from major technology
    companies (OpenAI, Google Research/DeepMind, Microsoft Research, NVIDIA,
    Apple Machine Learning Research, AWS). Treats company announcements as claims
    from interested parties rather than independent verification.
    """

    source_id = "tech_official_research_feeds"
    source_name = "Official Technology Research & Engineering Feeds"
    category = SourceCategory.OFFICIAL_INSTITUTION
    country_code = "GLOBAL"
    base_url = "https://research.google/blog/"

    OFFICIAL_FEEDS: tuple[tuple[str, str], ...] = (
        ("OpenAI", "https://openai.com/news/rss.xml"),
        ("Google DeepMind", "https://deepmind.google/blog/rss.xml"),
        ("Microsoft Research", "https://www.microsoft.com/en-us/research/feed/"),
        ("NVIDIA", "https://blogs.nvidia.com/feed/"),
        ("Apple ML Research", "https://machinelearning.apple.com/rss.xml"),
    )

    async def fetch_recent(self, limit: int = 8) -> list[NormalizedDocument]:
        collected: list[NormalizedDocument] = []
        per_feed = max(1, min(3, limit))
        for company, feed_url in self.OFFICIAL_FEEDS:
            if len(collected) >= limit:
                break
            try:
                xml_text = await self.safe_get_text(feed_url)
                collected.extend(self.parse_feed(company, xml_text, limit=per_feed))
            except Exception:  # noqa: BLE001
                continue
        return collected[:limit]

    def parse_feed(self, company: str, xml_text: str, limit: int = 3) -> list[NormalizedDocument]:
        root = ET.fromstring(xml_text)
        now = self.utc_now()
        docs: list[NormalizedDocument] = []

        # RSS <item>
        items = root.findall(".//item")
        if items:
            for item in items[:limit]:
                title = _clean_text(item.findtext("title"))
                link = _clean_text(item.findtext("link"))
                desc = _clean_text(item.findtext("description"))
                pub_raw = _clean_text(item.findtext("pubDate"))
                pub_dt = self._parse_rfc_or_iso(pub_raw)
                if not title or not link.startswith("http"):
                    continue
                stage = classify_tech_project_stage(title, desc)
                docs.append(
                    NormalizedDocument(
                        source_id=self.source_id,
                        url=link.replace("http://", "https://"),
                        canonical_title=title[:480],
                        original_language="en",
                        doc_type="COMPANY_RESEARCH_RELEASE",
                        institution_name=company,
                        published_at=pub_dt,
                        retrieved_at=now,
                        content_hash_sha256=self.sha256_text(f"{company}|{link}|{title}"),
                        excerpt=desc[:700] or f"Official technical release published by {company}.",
                        epistemic_default=EpistemicClass.OFFICIAL_STATEMENT,
                        institutional_status=stage,
                    )
                )
            return docs

        # Atom <entry>
        for entry in root.findall("atom:entry", _ATOM_NS)[:limit]:
            title = _clean_text(entry.findtext("atom:title", default="", namespaces=_ATOM_NS))
            summary = _clean_text(entry.findtext("atom:summary", default="", namespaces=_ATOM_NS))
            link_el = entry.find("atom:link", _ATOM_NS)
            link = (link_el.attrib.get("href", "") if link_el is not None else "").strip()
            pub_raw = _clean_text(
                entry.findtext("atom:published", default="", namespaces=_ATOM_NS)
                or entry.findtext("atom:updated", default="", namespaces=_ATOM_NS)
            )
            if not title or not link.startswith("http"):
                continue
            stage = classify_tech_project_stage(title, summary)
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=link.replace("http://", "https://"),
                    canonical_title=title[:480],
                    original_language="en",
                    doc_type="COMPANY_RESEARCH_RELEASE",
                    institution_name=company,
                    published_at=self._parse_rfc_or_iso(pub_raw),
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{company}|{link}|{title}"),
                    excerpt=summary[:700] or f"Official research update published by {company}.",
                    epistemic_default=EpistemicClass.OFFICIAL_STATEMENT,
                    institutional_status=stage,
                )
            )
        return docs

    def _parse_rfc_or_iso(self, raw: str) -> datetime | None:
        if not raw:
            return None
        iso = self.parse_iso_datetime(raw)
        if iso is not None:
            return iso
        try:
            dt = email.utils.parsedate_to_datetime(raw)
            if dt.tzinfo is None:
                return dt.replace(tzinfo=timezone.utc)
            return dt.astimezone(timezone.utc)
        except (TypeError, ValueError):
            return None
