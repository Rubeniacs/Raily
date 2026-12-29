from __future__ import annotations

import hashlib
from urllib.parse import urlparse

from app.schemas import DraftArticle, EpistemicClass, QAResult

PLACEHOLDER_FORBIDDEN = (
    "pending integration",
    "template ready",
    "lorem ipsum",
    "example.com",
    "placeholder",
)


def compute_event_fingerprint(pillar: str, institution: str, institutional_status: str, doc_hashes: list[str]) -> str:
    """
    Deterministic status fingerprint used to detect material changes across 8-hour editions (Section 30).
    Identical fingerprints suppress duplicate republication of unchanged events.
    """
    normalized = "|".join([pillar.strip().upper(), institution.strip().upper(), institutional_status.strip().upper(), *sorted(doc_hashes)])
    return hashlib.sha256(normalized.encode("utf-8")).hexdigest()


def should_republish_event(existing_fingerprint: str | None, new_fingerprint: str) -> bool:
    """Returns True ONLY when the event is new or has materially changed."""
    if not existing_fingerprint:
        return True
    return existing_fingerprint != new_fingerprint


def run_editorial_qa_gate(article: DraftArticle) -> QAResult:
    """
    Hard-Fail Editorial Quality Assurance Gate (Section 39).
    An article failing any critical safeguard is quarantined and NEVER published.
    """
    reasons: list[str] = []

    # 1. Headline & body substance
    if len(article.headline_id.strip()) < 15:
        reasons.append("Headline is too short or empty.")
    if len(article.body_markdown_id.strip()) < 120:
        reasons.append("Article body is too thin to provide institutional explanation.")

    # 2. Zero developer placeholders or fabricated domains
    combined_lower = f"{article.headline_id} {article.body_markdown_id}".lower()
    for bad in PLACEHOLDER_FORBIDDEN:
        if bad in combined_lower:
            reasons.append(f"Forbidden placeholder token detected: '{bad}'")

    # 3. Grounding in evidence + epistemic distinction (Section 21)
    if not article.evidences:
        reasons.append("Missing structured evidence points supporting central claims.")
    else:
        has_grounding = any(
            e.epistemic_class in {
                EpistemicClass.VERIFIED_FACT,
                EpistemicClass.STATISTICAL_DATA,
                EpistemicClass.OFFICIAL_STATEMENT,
                EpistemicClass.ACADEMIC_FINDING,
            }
            for e in article.evidences
        )
        if not has_grounding:
            reasons.append("Article contains only interpretations without grounded source evidence.")

    # 4. Legislative status integrity (Section 4): NEVER treat an introduced bill as enacted law
    if article.claims_enacted_law and article.verified_enacted_law is False:
        reasons.append("Legislative status violation: bill claimed as enacted law when primary record shows not enacted.")

    # 5. Mandatory "Baca versi lain" verified HTTPS links (Section 22)
    if not article.alternative_sources:
        reasons.append("Missing mandatory 'Baca versi lain' alternative-reading source links.")
    for src in article.alternative_sources:
        parsed = urlparse(str(src.url))
        if parsed.scheme != "https" or not parsed.netloc:
            reasons.append(f"Invalid or non-HTTPS citation URL: {src.url}")
        if parsed.netloc.endswith("example.com") or parsed.netloc.endswith("example.org"):
            reasons.append(f"Fabricated example domain detected in citation: {src.url}")
        if len(src.perspective_id.strip()) < 10:
            reasons.append(f"Citation '{src.title}' is missing perspective explanation in Bahasa Indonesia.")

    return QAResult(passed=len(reasons) == 0, reasons=reasons)
