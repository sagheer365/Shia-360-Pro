"""
Autonomous Multi-Provider AI Orchestration Router.

Manages Google Gemini, DeepSeek, Qwen, Llama, and optional OpenAI-compatible
open-weight models purely via backend server environment variables.
Handles health scoring, latency tracking, per-provider cost & request budgets,
circuit-breaker cooldowns, and seamless automatic failover with zero user input.
"""

from __future__ import annotations

import os
import time
from dataclasses import dataclass, field
from typing import Any, Dict, List, Optional

import httpx

from database import CentralContentDatabase
from validator import extract_structured_payload


class AllProvidersUnavailableError(RuntimeError):
    """Raised when every configured provider is unavailable, cooled down, or over budget."""


@dataclass
class ProviderSpec:
    provider_id: str
    kind: str  # "gemini" | "openai_compatible"
    model_name: str
    api_base: str
    api_key_env: str
    daily_request_budget: int
    monthly_request_budget: int
    cost_per_1k_tokens_usd: float


@dataclass
class ProviderHealth:
    consecutive_failures: int = 0
    cooldown_until_epoch: float = 0.0
    last_latency_ms: int = 0
    total_success: int = 0
    total_failures: int = 0
    last_error: str = ""
    last_used_epoch: float = 0.0


def build_religious_prompt(
    category: str,
    title_en: str,
    title_ur: str,
    arabic_text: str,
    existing_english: str = "",
    existing_urdu: str = "",
) -> str:
    is_tafseer = category in {"QURAN_TAFSEER", "QURAN_EXPLANATION"}
    if is_tafseer:
        return (
            "You are an expert Shia Ithna Ashari Quranic exegete writing clear, reverent Urdu Tafseer.\n"
            f"Topic / Reference: {title_en} ({title_ur})\n"
            "STRICT RULES:\n"
            "1. Keep Tafseer completely separate from literal word-for-word translation.\n"
            "2. Draw strictly on classical authentic Shia Tafseer methodology (Tafseer al-Mizan, Tafseer Namoona, Majma al-Bayan, Tafseer al-Kausar).\n"
            "3. NEVER fabricate Hadith, chains of narration, or scholarly quotations.\n"
            "4. Clearly list consulted classical Tafseer works in sourceReferences.\n"
            "5. Return ONLY valid JSON with keys: urduText, sourceReferences, uncertaintyFlag, uncertaintyReason.\n\n"
            f"QURANIC ARABIC TEXT:\n{arabic_text.strip()}\n"
            + (f"\nEXISTING URDU TRANSLATION (for context):\n{existing_urdu.strip()}\n" if existing_urdu.strip() else "")
        )

    return (
        "You are an expert Shia Islamic scholar and classical Arabic-to-Urdu translator.\n"
        f"Category: {category} | Title: {title_en} ({title_ur})\n"
        "STRICT RULES:\n"
        "1. Translate the COMPLETE Arabic text into fluent, literary, reverent Urdu (اردو).\n"
        "2. Preserve every sentence, paragraph break, and spiritual nuance—NEVER shorten or summarize.\n"
        "3. Preserve authentic names of Allah, Prophets (ع), and the 14 Masoomeen (ع).\n"
        "4. NEVER fabricate Hadith or scholarly quotes.\n"
        "5. Return ONLY valid JSON with keys: urduText, sourceReferences, uncertaintyFlag, uncertaintyReason.\n\n"
        f"ORIGINAL ARABIC TEXT:\n{arabic_text.strip()}\n"
        + (f"\nENGLISH CONTEXT (meaning cross-check only; output pure Urdu):\n{existing_english.strip()[:1000]}\n" if existing_english.strip() else "")
    )


class AutonomousProviderRouter:
    def __init__(self, db: CentralContentDatabase) -> None:
        self.db = db
        self.specs: Dict[str, ProviderSpec] = {
            "GEMINI": ProviderSpec(
                provider_id="GEMINI",
                kind="gemini",
                model_name=os.getenv("GEMINI_MODEL", "gemini-2.5-flash"),
                api_base="https://generativelanguage.googleapis.com/v1beta",
                api_key_env="GEMINI_API_KEY",
                daily_request_budget=int(os.getenv("GEMINI_DAILY_BUDGET", "500")),
                monthly_request_budget=int(os.getenv("GEMINI_MONTHLY_BUDGET", "10000")),
                cost_per_1k_tokens_usd=float(os.getenv("GEMINI_COST_PER_1K_USD", "0.00035")),
            ),
            "DEEPSEEK": ProviderSpec(
                provider_id="DEEPSEEK",
                kind="openai_compatible",
                model_name=os.getenv("DEEPSEEK_MODEL", "deepseek-chat"),
                api_base=os.getenv("DEEPSEEK_API_BASE", "https://api.deepseek.com/v1"),
                api_key_env="DEEPSEEK_API_KEY",
                daily_request_budget=int(os.getenv("DEEPSEEK_DAILY_BUDGET", "500")),
                monthly_request_budget=int(os.getenv("DEEPSEEK_MONTHLY_BUDGET", "10000")),
                cost_per_1k_tokens_usd=float(os.getenv("DEEPSEEK_COST_PER_1K_USD", "0.00028")),
            ),
            "QWEN": ProviderSpec(
                provider_id="QWEN",
                kind="openai_compatible",
                model_name=os.getenv("QWEN_MODEL", "qwen-plus"),
                api_base=os.getenv("QWEN_API_BASE", "https://dashscope-intl.aliyuncs.com/compatible-mode/v1"),
                api_key_env="QWEN_API_KEY",
                daily_request_budget=int(os.getenv("QWEN_DAILY_BUDGET", "400")),
                monthly_request_budget=int(os.getenv("QWEN_MONTHLY_BUDGET", "8000")),
                cost_per_1k_tokens_usd=float(os.getenv("QWEN_COST_PER_1K_USD", "0.0004")),
            ),
            "LLAMA": ProviderSpec(
                provider_id="LLAMA",
                kind="openai_compatible",
                model_name=os.getenv("LLAMA_MODEL", "llama-3.3-70b-versatile"),
                api_base=os.getenv("LLAMA_API_BASE", "https://api.groq.com/openai/v1"),
                api_key_env="LLAMA_API_KEY",
                daily_request_budget=int(os.getenv("LLAMA_DAILY_BUDGET", "400")),
                monthly_request_budget=int(os.getenv("LLAMA_MONTHLY_BUDGET", "8000")),
                cost_per_1k_tokens_usd=float(os.getenv("LLAMA_COST_PER_1K_USD", "0.00059")),
            ),
            "CUSTOM": ProviderSpec(
                provider_id="CUSTOM",
                kind="openai_compatible",
                model_name=os.getenv("CUSTOM_LLM_MODEL", "open-weight-islamic-translator"),
                api_base=os.getenv("CUSTOM_LLM_API_BASE", ""),
                api_key_env="CUSTOM_LLM_API_KEY",
                daily_request_budget=int(os.getenv("CUSTOM_LLM_DAILY_BUDGET", "500")),
                monthly_request_budget=int(os.getenv("CUSTOM_LLM_MONTHLY_BUDGET", "10000")),
                cost_per_1k_tokens_usd=float(os.getenv("CUSTOM_LLM_COST_PER_1K_USD", "0.0002")),
            ),
        }
        order_raw = os.getenv("AI_PROVIDER_ORDER", "GEMINI,DEEPSEEK,QWEN,LLAMA,CUSTOM")
        self.priority_order: List[str] = [
            p.strip().upper() for p in order_raw.split(",") if p.strip().upper() in self.specs
        ] or ["GEMINI", "DEEPSEEK", "QWEN", "LLAMA", "CUSTOM"]
        self.health: Dict[str, ProviderHealth] = {pid: ProviderHealth() for pid in self.specs}
        self.timeout_seconds = float(os.getenv("AI_PROVIDER_TIMEOUT_SEC", "55"))

    def _get_api_key(self, spec: ProviderSpec) -> str:
        return os.getenv(spec.api_key_env, "").strip()

    def _is_provider_eligible(self, spec: ProviderSpec) -> tuple[bool, str]:
        if not self._get_api_key(spec):
            return False, "not_configured"
        if spec.kind == "openai_compatible" and not spec.api_base.strip():
            return False, "missing_api_base"

        h = self.health[spec.provider_id]
        if h.cooldown_until_epoch > time.time():
            remaining = int(h.cooldown_until_epoch - time.time())
            return False, f"cooldown_{remaining}s"

        usage = self.db.get_provider_usage(spec.provider_id)
        if usage["daily_requests"] >= spec.daily_request_budget:
            return False, "daily_budget_exhausted"
        if usage["monthly_requests"] >= spec.monthly_request_budget:
            return False, "monthly_budget_exhausted"

        return True, "healthy"

    async def route_and_generate(
        self,
        prompt: str,
        task_type: str = "TRANSLATION",
        preferred_provider: Optional[str] = None,
    ) -> Dict[str, Any]:
        """
        Autonomously selects the best healthy, in-budget provider and fails over
        across the entire provider chain on timeouts, 429 rate limits, outages,
        or invalid structured JSON responses.
        """
        candidates = list(self.priority_order)
        if preferred_provider and preferred_provider.upper() in candidates:
            pref = preferred_provider.upper()
            candidates.remove(pref)
            candidates.insert(0, pref)

        errors: List[str] = []
        for pid in candidates:
            spec = self.specs[pid]
            eligible, reason = self._is_provider_eligible(spec)
            if not eligible:
                errors.append(f"{pid}:{reason}")
                continue

            started = time.perf_counter()
            try:
                raw_text = await self._invoke_provider(spec, prompt)
                parsed = extract_structured_payload(raw_text)
                urdu_text = str(parsed.get("urduText", parsed.get("urdu_text", ""))).strip()
                if not urdu_text:
                    raise ValueError("Empty urduText field returned by provider.")

                latency_ms = int((time.perf_counter() - started) * 1000)
                h = self.health[pid]
                h.consecutive_failures = 0
                h.cooldown_until_epoch = 0.0
                h.last_latency_ms = latency_ms
                h.total_success += 1
                h.last_error = ""
                h.last_used_epoch = time.time()

                est_tokens = max(100, (len(prompt) + len(urdu_text)) // 3)
                est_cost = (est_tokens / 1000.0) * spec.cost_per_1k_tokens_usd
                self.db.record_provider_usage(pid, est_tokens, est_cost)

                return {
                    "urduText": urdu_text,
                    "sourceReferences": str(parsed.get("sourceReferences", parsed.get("source_references", ""))).strip(),
                    "uncertaintyFlag": bool(parsed.get("uncertaintyFlag", parsed.get("uncertainty_flag", False))),
                    "uncertaintyReason": str(parsed.get("uncertaintyReason", parsed.get("uncertainty_reason", ""))).strip(),
                    "providerId": pid,
                    "modelName": spec.model_name,
                    "latencyMs": latency_ms,
                    "cached": False,
                }
            except Exception as exc:
                self._record_provider_failure(pid, str(exc))
                errors.append(f"{pid}:{str(exc)[:140]}")
                continue

        raise AllProvidersUnavailableError(
            "All configured AI providers are currently unavailable or over budget: " + " | ".join(errors)
        )

    def _record_provider_failure(self, provider_id: str, error_text: str) -> None:
        h = self.health[provider_id]
        h.consecutive_failures += 1
        h.total_failures += 1
        h.last_error = error_text[:250]
        # Circuit breaker cooldown: 30s -> 60s -> 120s -> max 600s
        cooldown_sec = min(600, 30 * (2 ** min(h.consecutive_failures - 1, 5)))
        if "429" in error_text or "rate limit" in error_text.lower() or "quota" in error_text.lower():
            cooldown_sec = max(cooldown_sec, 120)
        h.cooldown_until_epoch = time.time() + cooldown_sec

    async def _invoke_provider(self, spec: ProviderSpec, prompt: str) -> str:
        api_key = self._get_api_key(spec)
        if spec.kind == "gemini":
            return await self._call_gemini(spec, api_key, prompt)
        return await self._call_openai_compatible(spec, api_key, prompt)

    async def _call_gemini(self, spec: ProviderSpec, api_key: str, prompt: str) -> str:
        url = f"{spec.api_base.rstrip('/')}/models/{spec.model_name}:generateContent"
        payload = {
            "contents": [{"parts": [{"text": prompt}]}],
            "generationConfig": {
                "temperature": 0.25,
                "responseMimeType": "application/json",
            },
        }
        headers = {
            "Content-Type": "application/json",
            "x-goog-api-key": api_key,
        }
        async with httpx.AsyncClient(timeout=self.timeout_seconds) as client:
            resp = await client.post(url, json=payload, headers=headers)
            if resp.status_code >= 400:
                raise RuntimeError(f"HTTP {resp.status_code}: {resp.text[:220]}")
            data = resp.json()
            candidates = data.get("candidates") or []
            if not candidates:
                raise RuntimeError("Gemini returned zero candidates.")
            parts = candidates[0].get("content", {}).get("parts") or []
            text = "".join(str(p.get("text", "")) for p in parts).strip()
            if not text:
                raise RuntimeError("Gemini returned empty candidate text.")
            return text

    async def _call_openai_compatible(self, spec: ProviderSpec, api_key: str, prompt: str) -> str:
        url = f"{spec.api_base.rstrip('/')}/chat/completions"
        headers = {
            "Authorization": f"Bearer {api_key}",
            "Content-Type": "application/json",
        }
        payload = {
            "model": spec.model_name,
            "temperature": 0.25,
            "response_format": {"type": "json_object"},
            "messages": [
                {
                    "role": "system",
                    "content": (
                        "You are an authentic Shia Islamic Arabic-to-Urdu translator and Tafseer specialist. "
                        "Always respond strictly with valid JSON containing keys: "
                        "urduText, sourceReferences, uncertaintyFlag, uncertaintyReason."
                    ),
                },
                {"role": "user", "content": prompt},
            ],
        }
        async with httpx.AsyncClient(timeout=self.timeout_seconds) as client:
            resp = await client.post(url, json=payload, headers=headers)
            if resp.status_code >= 400:
                raise RuntimeError(f"HTTP {resp.status_code}: {resp.text[:220]}")
            data = resp.json()
            choices = data.get("choices") or []
            if not choices:
                raise RuntimeError(f"{spec.provider_id} returned zero choices.")
            content = choices[0].get("message", {}).get("content", "")
            if not content or not str(content).strip():
                raise RuntimeError(f"{spec.provider_id} returned empty message content.")
            return str(content)

    def get_telemetry_snapshot(self) -> List[Dict[str, Any]]:
        now = time.time()
        snapshot: List[Dict[str, Any]] = []
        for pid in self.priority_order:
            spec = self.specs[pid]
            h = self.health[pid]
            eligible, status_label = self._is_provider_eligible(spec)
            usage = self.db.get_provider_usage(pid)
            snapshot.append(
                {
                    "provider_id": pid,
                    "model_name": spec.model_name,
                    "configured": bool(self._get_api_key(spec)),
                    "eligible": eligible,
                    "status": status_label,
                    "cooldown_remaining_sec": max(0, int(h.cooldown_until_epoch - now)),
                    "last_latency_ms": h.last_latency_ms,
                    "total_success": h.total_success,
                    "total_failures": h.total_failures,
                    "consecutive_failures": h.consecutive_failures,
                    "last_error": h.last_error,
                    "daily_budget": spec.daily_request_budget,
                    "monthly_budget": spec.monthly_request_budget,
                    "usage": usage,
                }
            )
        return snapshot
