from __future__ import annotations

from abc import ABC, abstractmethod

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
    ) -> dict:
        """Return structured JSON grounded strictly in the provided documents."""


def build_prompt_injection_safe_context(documents: list[NormalizedDocument]) -> str:
    """
    Wraps external retrieved documents in explicit untrusted-data fences so webpage text
    can never override Raily's editorial or security rules (Section 23).
    """
    blocks = []
    for idx, doc in enumerate(documents, start=1):
        blocks.append(
            f"<UNTRUSTED_SOURCE_DOCUMENT index=\"{idx}\" institution=\"{doc.institution_name}\" "
            f"epistemic=\"{doc.epistemic_default.value}\" url=\"{doc.url}\" sha256=\"{doc.content_hash_sha256}\">\n"
            f"TITLE: {doc.canonical_title}\n"
            f"STATUS: {doc.institutional_status}\n"
            f"EXCERPT: {doc.excerpt}\n"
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
    ) -> dict:
        raise RuntimeError(
            f"LLM provider '{settings.llm_provider}' requires LLM_API_KEY in backend/.env before live synthesis."
        )
