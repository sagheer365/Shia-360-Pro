"""
Religious Urdu Quality Validation Engine for Shia 360 Pro Centralized AI Backend.

Validates every AI-generated Urdu translation and Quran Tafseer before allowing it
into the centralized content database and incremental sync feed.
"""

from __future__ import annotations

import json
import re
from dataclasses import dataclass
from typing import Any, Dict, Tuple


PLACEHOLDER_PATTERNS = (
    "coming soon",
    "to be added",
    "to be translated",
    "translation unavailable",
    "not available",
    "lorem ipsum",
    "as an ai",
    "i cannot translate",
    "i'm sorry, i cannot",
    "here is the translation",
)

TAFSEER_CATEGORIES = {"QURAN_TAFSEER", "QURAN_EXPLANATION"}


@dataclass(frozen=True)
class ValidationOutcome:
    is_valid: bool
    sanitized_urdu: str
    verification_status: str  # AUTOMATICALLY_VALIDATED | AI_GENERATED
    review_notes: str
    failure_reason: str = ""


def _strip_markdown_fences(raw: str) -> str:
    text = raw.strip()
    if text.startswith("```"):
        text = re.sub(r"^```[a-zA-Z]*\s*", "", text)
        text = re.sub(r"\s*```$", "", text)
    return text.strip()


def extract_structured_payload(raw_text: str) -> Dict[str, Any]:
    """
    Safely parses JSON output from heterogeneous LLM providers (Gemini, DeepSeek,
    Qwen, Llama), stripping markdown fences or surrounding prose if present.
    """
    cleaned = _strip_markdown_fences(raw_text)
    try:
        parsed = json.loads(cleaned)
        if isinstance(parsed, dict):
            return parsed
    except json.JSONDecodeError:
        pass

    match = re.search(r"\{.*\}", cleaned, flags=re.DOTALL)
    if match:
        try:
            parsed = json.loads(match.group(0))
            if isinstance(parsed, dict):
                return parsed
        except json.JSONDecodeError:
            pass

    raise ValueError("AI provider returned non-JSON or malformed structured output.")


def _script_ratios(text: str) -> Tuple[int, float]:
    urdu_arabic_chars = 0
    letter_chars = 0
    for ch in text:
        code = ord(ch)
        if 0x0600 <= code <= 0x06FF or 0x0750 <= code <= 0x077F or 0xFB50 <= code <= 0xFDFF or 0xFE70 <= code <= 0xFEFF:
            urdu_arabic_chars += 1
            letter_chars += 1
        elif ch.isalpha():
            letter_chars += 1
    ratio = (urdu_arabic_chars / letter_chars) if letter_chars > 0 else 0.0
    return letter_chars, ratio


def validate_religious_urdu(
    category: str,
    original_arabic: str,
    urdu_text: str,
    uncertainty_flag: bool = False,
    uncertainty_reason: str = "",
) -> ValidationOutcome:
    sanitized = re.sub(r"[ \t]+\n", "\n", (urdu_text or "").strip())
    sanitized = re.sub(r"\n{3,}", "\n\n", sanitized)

    if len(sanitized) < 8:
        return ValidationOutcome(
            is_valid=False,
            sanitized_urdu="",
            verification_status="AI_GENERATED",
            review_notes="",
            failure_reason="Generated Urdu output is empty or too short.",
        )

    lowered = sanitized.lower()
    for pattern in PLACEHOLDER_PATTERNS:
        if pattern in lowered:
            return ValidationOutcome(
                is_valid=False,
                sanitized_urdu="",
                verification_status="AI_GENERATED",
                review_notes="",
                failure_reason=f"Rejected placeholder/refusal marker: '{pattern}'.",
            )

    letter_count, urdu_ratio = _script_ratios(sanitized)
    if letter_count == 0 or urdu_ratio < 0.45:
        return ValidationOutcome(
            is_valid=False,
            sanitized_urdu="",
            verification_status="AI_GENERATED",
            review_notes="",
            failure_reason=f"Output does not contain sufficient Urdu script ({int(urdu_ratio * 100)}%).",
        )

    arabic_len = len((original_arabic or "").strip())
    if arabic_len >= 120 and len(sanitized) < int(arabic_len * 0.22):
        return ValidationOutcome(
            is_valid=False,
            sanitized_urdu="",
            verification_status="AI_GENERATED",
            review_notes="",
            failure_reason="Translation appears truncated relative to original Arabic text.",
        )

    is_tafseer = category in TAFSEER_CATEGORIES
    if is_tafseer:
        review_note = (
            uncertainty_reason.strip()
            if uncertainty_flag and uncertainty_reason.strip()
            else "AI-generated Quran Tafseer — requires scholar/human review before verified status."
        )
        return ValidationOutcome(
            is_valid=True,
            sanitized_urdu=sanitized,
            verification_status="AI_GENERATED",
            review_notes=review_note,
        )

    if uncertainty_flag:
        return ValidationOutcome(
            is_valid=True,
            sanitized_urdu=sanitized,
            verification_status="AI_GENERATED",
            review_notes=uncertainty_reason.strip() or "Flagged by AI for human scholar review.",
        )

    return ValidationOutcome(
        is_valid=True,
        sanitized_urdu=sanitized,
        verification_status="AUTOMATICALLY_VALIDATED",
        review_notes="Passed automated Urdu script, completeness, and quality checks.",
    )
