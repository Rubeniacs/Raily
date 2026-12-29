from __future__ import annotations

import re
import xml.etree.ElementTree as ET
from datetime import datetime, timezone

from app.adapters.base import SourceAdapter
from app.schemas import EpistemicClass, NormalizedDocument, SourceCategory

ATOM_NS = {"atom": "http://www.w3.org/2005/Atom"}


def _strip_html(raw: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", " ", raw or "")).strip()


class TheConversationAdapter(SourceAdapter):
    """
    Phase 7 Personal Intellectual Newspaper Adapter:
    The Conversation Indonesia & Global (Creative Commons CC-BY-ND 4.0) —
    scholarly essays on political economy, history, philosophy, technology, and culture.
    """

    source_id = "personal_the_conversation"
    source_name = "The Conversation (Indonesia & Global · CC-BY-ND)"
    category = SourceCategory.ACADEMIC
    country_code = "INTL"
    base_url = "https://theconversation.com"

    FEEDS = [
        ("id", "The Conversation Indonesia", "https://theconversation.com/id/articles.atom"),
        ("en", "The Conversation Global", "https://theconversation.com/global/home-page.atom"),
    ]

    async def fetch_recent(self, limit: int = 8) -> list[NormalizedDocument]:
        now = self.utc_now()
        docs: list[NormalizedDocument] = []
        per_feed = max(2, limit // 2)
        for lang, publisher, feed_url in self.FEEDS:
            try:
                xml_text = await self.safe_get_text(feed_url)
                root = ET.fromstring(xml_text)
            except Exception:  # noqa: BLE001
                continue
            added = 0
            for entry in root.findall("atom:entry", ATOM_NS):
                if added >= per_feed or len(docs) >= limit:
                    break
                title = (entry.findtext("atom:title", default="", namespaces=ATOM_NS) or "").strip()
                link_el = entry.find("atom:link[@rel='alternate']", ATOM_NS) or entry.find("atom:link", ATOM_NS)
                url = (link_el.attrib.get("href", "") if link_el is not None else "").strip()
                if not url.startswith("https://") or len(title) < 12:
                    continue
                pub_raw = entry.findtext("atom:published", default="", namespaces=ATOM_NS)
                summary_raw = (
                    entry.findtext("atom:summary", default="", namespaces=ATOM_NS)
                    or entry.findtext("atom:content", default="", namespaces=ATOM_NS)
                )
                excerpt = _strip_html(summary_raw)[:600] or title
                added += 1
                docs.append(
                    NormalizedDocument(
                        source_id=self.source_id,
                        url=url,
                        canonical_title=title,
                        original_language=lang,
                        doc_type="ACADEMIC_ESSAY",
                        institution_name=publisher,
                        published_at=self.parse_iso_datetime(pub_raw),
                        retrieved_at=now,
                        content_hash_sha256=self.sha256_text(f"{url}|{title}"),
                        excerpt=excerpt,
                        epistemic_default=EpistemicClass.ACADEMIC_FINDING,
                        institutional_status="PUBLISHED_CC_BY_ND",
                    )
                )
        return docs


class WikimediaHistoryAdapter(SourceAdapter):
    """
    Phase 7 Personal Historical & Institutional Evolution Adapter:
    Wikimedia On This Day API (CC-BY-SA 4.0).
    """

    source_id = "personal_wikimedia_history"
    source_name = "Wikimedia On This Day (CC-BY-SA 4.0)"
    category = SourceCategory.ACADEMIC
    country_code = "INTL"
    base_url = "https://api.wikimedia.org"

    async def fetch_recent(self, limit: int = 5) -> list[NormalizedDocument]:
        now = datetime.now(timezone.utc)
        url = f"{self.base_url}/feed/v1/wikipedia/en/onthisday/selected/{now.month:02d}/{now.day:02d}"
        payload = await self.safe_get_json(url)
        if not isinstance(payload, dict):
            return []

        docs: list[NormalizedDocument] = []
        for ev in (payload.get("selected") or [])[:limit]:
            if not isinstance(ev, dict):
                continue
            text = str(ev.get("text", "")).strip()
            year = ev.get("year")
            pages = ev.get("pages") or []
            first = pages[0] if pages and isinstance(pages[0], dict) else {}
            page_url = (
                first.get("content_urls", {}).get("desktop", {}).get("page", "")
                if isinstance(first, dict)
                else ""
            )
            title = str(first.get("normalizedtitle") or first.get("title") or text[:60]).strip()
            if not page_url.startswith("https://") or len(text) < 15:
                continue
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=page_url,
                    canonical_title=f"{year}: {title}" if year else title,
                    original_language="en",
                    doc_type="HISTORY_RECORD",
                    institution_name="Wikimedia Foundation (CC-BY-SA)",
                    published_at=None,
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{page_url}|{year}|{text}"),
                    excerpt=text[:600],
                    epistemic_default=EpistemicClass.ACADEMIC_FINDING,
                    institutional_status=f"YEAR_{year}" if year else "HISTORICAL",
                )
            )
        return docs


class OpenLibraryBooksAdapter(SourceAdapter):
    """
    Phase 7 Personal Books & Intellectual Publishing Adapter:
    Internet Archive Open Library Search API (Open Data).
    Rotates across political economy, institutional history, philosophy, and technology.
    """

    source_id = "personal_open_library"
    source_name = "Internet Archive Open Library (Open Data)"
    category = SourceCategory.ACADEMIC
    country_code = "INTL"
    base_url = "https://openlibrary.org"

    SUBJECT_QUERIES = (
        "political economy institutions",
        "economic history state formation",
        "moral philosophy rationality",
        "semiconductor industrial policy",
    )

    async def fetch_recent(self, limit: int = 4) -> list[NormalizedDocument]:
        now = self.utc_now()
        # Rotate topic deterministically by day-of-year to prevent repetitive book discovery
        query = self.SUBJECT_QUERIES[now.timetuple().tm_yday % len(self.SUBJECT_QUERIES)]
        payload = await self.safe_get_json(
            f"{self.base_url}/search.json",
            params={
                "q": query,
                "limit": limit,
                "fields": "key,title,author_name,first_publish_year,publisher",
            },
        )
        if not isinstance(payload, dict):
            return []

        docs: list[NormalizedDocument] = []
        for item in payload.get("docs", [])[:limit]:
            if not isinstance(item, dict):
                continue
            key = str(item.get("key", "")).strip()
            title = str(item.get("title", "")).strip()
            if not key or not title:
                continue
            authors = item.get("author_name") or []
            author = str(authors[0]) if authors else "Unknown author"
            year = item.get("first_publish_year") or "N/A"
            pubs = item.get("publisher") or []
            pub = str(pubs[0]) if pubs else "Open Library"
            url = f"{self.base_url}{key}"
            excerpt = f"Buku: {title} oleh {author} ({year}, {pub}) — ditemukan pada topik '{query}'."
            docs.append(
                NormalizedDocument(
                    source_id=self.source_id,
                    url=url,
                    canonical_title=f"{title} — {author} ({year})",
                    original_language="en",
                    doc_type="BOOK_RECORD",
                    institution_name=f"Open Library · {pub}",
                    published_at=None,
                    retrieved_at=now,
                    content_hash_sha256=self.sha256_text(f"{url}|{title}"),
                    excerpt=excerpt,
                    epistemic_default=EpistemicClass.ACADEMIC_FINDING,
                    institutional_status=f"PUBLISHED_{year}",
                )
            )
        return docs
