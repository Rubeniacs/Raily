from __future__ import annotations

import hashlib
from abc import ABC, abstractmethod
from datetime import datetime, timezone

import httpx

from app.schemas import NormalizedDocument, SourceCategory


class SourceAdapter(ABC):
    """
    Base interface for modular institutional source adapters (Section 36).
    Enforces HTTPS-only fetches, SHA-256 document integrity hashing, explicit
    publication vs retrieval timestamps, and untrusted-input isolation.
    """

    source_id: str
    source_name: str
    category: SourceCategory
    country_code: str
    base_url: str

    MAX_RESPONSE_BYTES: int = 2 * 1024 * 1024

    @staticmethod
    def sha256_text(text: str) -> str:
        return hashlib.sha256(text.encode("utf-8", errors="ignore")).hexdigest()

    @staticmethod
    def utc_now() -> datetime:
        return datetime.now(timezone.utc)

    async def safe_get_json(self, url: str, params: dict | None = None, headers: dict | None = None) -> dict:
        if not url.lower().startswith("https://"):
            raise ValueError(f"Blocked non-HTTPS source URL: {url}")
        merged_headers = {"User-Agent": "RailyResearchBackend/1.0 (Institutional Intelligence Reader)"}
        if headers:
            merged_headers.update(headers)
        async with httpx.AsyncClient(timeout=20.0, follow_redirects=True) as client:
            resp = await client.get(url, params=params, headers=merged_headers)
            resp.raise_for_status()
            if len(resp.content) > self.MAX_RESPONSE_BYTES:
                raise ValueError("Remote payload exceeded 2 MB safety cap")
            return resp.json()

    @abstractmethod
    async def fetch_recent(self, limit: int = 10) -> list[NormalizedDocument]:
        """Discover and normalize recent official documents from this source."""
