from __future__ import annotations

from abc import ABC, abstractmethod
from html import escape
from typing import Any

from app.config import settings
from app.schemas import NormalizedDocument


class LLMProvider(ABC):
    """Pluggable LLM abstraction (Section 35) — keeps AI provider decoupled from editorial logic."""

    @abstractmethod
    async def synthesize_indonesian_article(
        self,
        environment: str,
        pillar: str,
        documents: list[NormalizedDocument],
    ) -> dict[str, Any]:
        """Return structured JSON grounded strictly in the provided documents."""


def _sanitize_untrusted_text(text: str) -> str:
    """Prevent untrusted external text from closing our prompt-injection XML fence."""
    return (
        text.replace("</UNTRUSTED_SOURCE_DOCUMENT>", "&lt;/UNTRUSTED_SOURCE_DOCUMENT&gt;")
        .replace("</untrusted_source_document>", "&lt;/untrusted_source_document&gt;")
    )


def build_prompt_injection_safe_context(documents: list[NormalizedDocument]) -> str:
    """
    Wraps external retrieved documents in explicit untrusted-data fences so webpage text
    can never override Raily's editorial or security rules (Section 23).
    """
    blocks: list[str] = []
    for idx, doc in enumerate(documents, start=1):
        safe_inst = escape(doc.institution_name, quote=True)
        safe_url = escape(doc.url, quote=True)
        safe_title = _sanitize_untrusted_text(doc.canonical_title)
        safe_status = _sanitize_untrusted_text(doc.institutional_status)
        safe_excerpt = _sanitize_untrusted_text(doc.excerpt)
        blocks.append(
            f'<UNTRUSTED_SOURCE_DOCUMENT index="{idx}" institution="{safe_inst}" '
            f'epistemic="{doc.epistemic_default.value}" url="{safe_url}" sha256="{doc.content_hash_sha256}">\n'
            f"TITLE: {safe_title}\n"
            f"STATUS: {safe_status}\n"
            f"EXCERPT: {safe_excerpt}\n"
            f"</UNTRUSTED_SOURCE_DOCUMENT>"
        )
    return "\n\n".join(blocks)


class UnconfiguredLLMProvider(LLMProvider):
    """Fails transparently when LLM_API_KEY is not set instead of fabricating articles."""

    async def synthesize_indonesian_article(
        self,
        environment: str,
        pillar: str,
        documents: list[NormalizedDocument],
    ) -> dict[str, Any]:
        raise RuntimeError(
            f"LLM provider '{settings.llm_provider}' requires LLM_API_KEY in backend/.env before live synthesis."
        )
