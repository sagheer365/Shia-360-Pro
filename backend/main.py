"""
Shia 360 Pro — Centralized Autonomous AI Gateway & Content Completion Backend.

Architecture:
  Shia Android App -> Secure AI Gateway -> Autonomous Multi-Provider Router
  (Gemini -> DeepSeek -> Qwen -> Llama -> Custom Open-Weight)
  -> Religious Urdu Quality Validator -> Centralized Content Database
  -> Incremental Delta Sync to Shia App.

Zero end-user API key configuration: all provider keys live strictly in backend
environment variables and never ship inside the Android APK.
"""

from __future__ import annotations

import asyncio
import hmac
import logging
import os
import time
from collections import defaultdict, deque
from contextlib import asynccontextmanager
from typing import Deque, Dict, List, Literal, Optional

from fastapi import Depends, FastAPI, Header, HTTPException, Query, Request
from pydantic import BaseModel, Field

from database import CentralContentDatabase, compute_prompt_hash, now_ms
from providers import (
    AllProvidersUnavailableError,
    AutonomousProviderRouter,
    build_religious_prompt,
)
from validator import TAFSEER_CATEGORIES, validate_religious_urdu

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(name)s: %(message)s")
logger = logging.getLogger("shia_ai_gateway")

CLIENT_GATEWAY_TOKEN = os.getenv("SHIA_GATEWAY_CLIENT_TOKEN", "").strip()
ADMIN_GATEWAY_TOKEN = os.getenv("SHIA_ADMIN_TOKEN", "").strip()
WORKER_ENABLED = os.getenv("SHIA_AUTONOMOUS_WORKER_ENABLED", "true").lower() == "true"
WORKER_POLL_SECONDS = max(2.0, float(os.getenv("SHIA_WORKER_POLL_SECONDS", "5.0")))
RATE_LIMIT_PER_MIN = max(10, int(os.getenv("SHIA_RATE_LIMIT_PER_MIN", "90")))

db = CentralContentDatabase()
router = AutonomousProviderRouter(db=db)


class SlidingWindowRateLimiter:
    def __init__(self, max_requests_per_minute: int) -> None:
        self.max_requests = max_requests_per_minute
        self._hits: Dict[str, Deque[float]] = defaultdict(deque)

    def check(self, key: str) -> None:
        now = time.time()
        window_start = now - 60.0
        bucket = self._hits[key]
        while bucket and bucket[0] < window_start:
            bucket.popleft()
        if len(bucket) >= self.max_requests:
            raise HTTPException(
                status_code=429,
                detail="Gateway rate limit exceeded. Please retry shortly.",
            )
        bucket.append(now)


rate_limiter = SlidingWindowRateLimiter(RATE_LIMIT_PER_MIN)


def _verify_bearer(authorization: Optional[str], expected: str, allow_open_dev: bool = False) -> None:
    if not expected:
        if allow_open_dev:
            return
        raise HTTPException(status_code=503, detail="Admin token is not configured on the server.")
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="Missing Bearer authentication token.")
    provided = authorization.removeprefix("Bearer ").strip()
    if not hmac.compare_digest(provided.encode("utf-8"), expected.encode("utf-8")):
        raise HTTPException(status_code=401, detail="Invalid authentication token.")


def require_client_auth(
    request: Request,
    authorization: Optional[str] = Header(default=None),
) -> None:
    client_ip = request.client.host if request.client else "unknown"
    rate_limiter.check(f"client:{client_ip}")
    _verify_bearer(authorization, CLIENT_GATEWAY_TOKEN, allow_open_dev=not bool(CLIENT_GATEWAY_TOKEN))


def require_admin_auth(
    request: Request,
    authorization: Optional[str] = Header(default=None),
) -> None:
    client_ip = request.client.host if request.client else "unknown"
    rate_limiter.check(f"admin:{client_ip}")
    _verify_bearer(authorization, ADMIN_GATEWAY_TOKEN, allow_open_dev=False)


# =============================================================================
# AUTONOMOUS BACKGROUND QUEUE WORKER (runs 24/7 even when Android app is closed)
# =============================================================================
async def autonomous_queue_worker(stop_event: asyncio.Event) -> None:
    recovered = db.recover_interrupted_jobs()
    if recovered:
        logger.info("Recovered %d interrupted background job(s) on startup.", recovered)

    while not stop_event.is_set():
        try:
            job = db.claim_next_due_job()
            if not job:
                await asyncio.wait_for(stop_event.wait(), timeout=WORKER_POLL_SECONDS)
                continue

            await _process_single_background_job(job)
            await asyncio.sleep(0.5)
        except asyncio.TimeoutError:
            continue
        except asyncio.CancelledError:
            break
        except Exception as exc:
            logger.exception("Autonomous worker loop recovered from unexpected error: %s", exc)
            await asyncio.sleep(3.0)


async def _process_single_background_job(job: Dict[str, object]) -> None:
    content_id = str(job["content_id"])
    category = str(job["category"])
    arabic_text = str(job["original_arabic"])
    retry_count = int(job["retry_count"])

    try:
        prompt = build_religious_prompt(
            category=category,
            title_en=str(job["title_en"]),
            title_ur=str(job["title_ur"]),
            arabic_text=arabic_text,
            existing_english=str(job["existing_english"]),
            existing_urdu=str(job["existing_urdu"]),
        )
        req_hash = compute_prompt_hash("BG_JOB", category, prompt)
        cached = db.get_cached_response(req_hash)
        if cached:
            result = cached
        else:
            result = await router.route_and_generate(
                prompt=prompt,
                task_type="TAFSEER" if category in TAFSEER_CATEGORIES else "TRANSLATION",
            )
            db.save_cached_response(req_hash, result, result["providerId"], result["modelName"])

        validation = validate_religious_urdu(
            category=category,
            original_arabic=arabic_text,
            urdu_text=str(result["urduText"]),
            uncertainty_flag=bool(result.get("uncertaintyFlag", False)),
            uncertainty_reason=str(result.get("uncertaintyReason", "")),
        )
        if not validation.is_valid:
            db.schedule_job_retry(content_id, validation.failure_reason, retry_count + 1)
            logger.warning("Validation failed for %s: %s", content_id, validation.failure_reason)
            return

        is_tafseer = category in TAFSEER_CATEGORIES
        refs = str(result.get("sourceReferences", "")).strip() or (
            "Classical Shia Tafseer (AI-Generated — Pending Human Review)"
            if is_tafseer
            else "Authentic Shia Islamic Library (AI Urdu Translation)"
        )

        db.complete_job_and_store_content(
            job=job,
            urdu_translation="" if is_tafseer else validation.sanitized_urdu,
            urdu_tafseer=validation.sanitized_urdu if is_tafseer else "",
            provider_id=str(result["providerId"]),
            model_name=str(result["modelName"]),
            source_references=refs,
            verification_status=validation.verification_status,
            review_notes=validation.review_notes,
        )
        logger.info("Completed %s via %s (%s)", content_id, result["providerId"], result["modelName"])
    except AllProvidersUnavailableError as exc:
        db.schedule_job_retry(content_id, str(exc), retry_count + 1)
        logger.warning("All providers unavailable for %s; scheduled automatic retry.", content_id)
    except Exception as exc:
        db.schedule_job_retry(content_id, str(exc), retry_count + 1)
        logger.exception("Background job failed for %s; scheduled automatic retry.", content_id)


@asynccontextmanager
async def lifespan(_: FastAPI):
    stop_event = asyncio.Event()
    worker_task: Optional[asyncio.Task] = None
    if WORKER_ENABLED:
        worker_task = asyncio.create_task(autonomous_queue_worker(stop_event))
    try:
        yield
    finally:
        stop_event.set()
        if worker_task:
            worker_task.cancel()
            try:
                await worker_task
            except asyncio.CancelledError:
                pass


app = FastAPI(
    title="Shia 360 Pro — Autonomous AI Gateway",
    version="2.0.0",
    lifespan=lifespan,
)


# =============================================================================
# REQUEST / RESPONSE SCHEMAS
# =============================================================================
AllowedCategory = Literal[
    "DUA",
    "ZIARAT",
    "QURAN_TRANSLATION",
    "QURAN_TAFSEER",
    "QURAN_EXPLANATION",
    "ISLAMIC_EVENT",
    "MASUM_BIO",
]


class GatewayProcessRequest(BaseModel):
    task_type: Literal["TRANSLATION", "TAFSEER"] = "TRANSLATION"
    category: AllowedCategory = "DUA"
    prompt: str = Field(..., min_length=12, max_length=24000)
    original_arabic: str = Field(default="", max_length=12000)


class MissingContentItem(BaseModel):
    content_id: str = Field(..., min_length=2, max_length=160)
    parent_id: str = Field(..., min_length=1, max_length=160)
    item_index: int = Field(default=0, ge=0, le=100000)
    category: AllowedCategory
    sequence_order: int = Field(default=100000, ge=0, le=10000000)
    title_en: str = Field(..., min_length=1, max_length=240)
    title_ur: str = Field(default="", max_length=240)
    surah_number: int = Field(default=0, ge=0, le=114)
    ayah_number: int = Field(default=0, ge=0, le=286)
    original_arabic: str = Field(..., min_length=4, max_length=12000)
    existing_english: str = Field(default="", max_length=6000)
    existing_urdu: str = Field(default="", max_length=6000)


class EnqueueBatchRequest(BaseModel):
    items: List[MissingContentItem] = Field(..., min_length=1, max_length=100)


class HumanReviewRequest(BaseModel):
    content_id: str = Field(..., min_length=2, max_length=160)
    verification_status: Literal["HUMAN_REVIEWED", "SCHOLAR_APPROVED"] = "HUMAN_REVIEWED"
    review_notes: str = Field(default="", max_length=500)


# =============================================================================
# ROUTES
# =============================================================================
@app.get("/health")
async def health():
    return {
        "status": "ok",
        "service": "shia-autonomous-ai-gateway",
        "server_time_ms": now_ms(),
    }


@app.post("/api/v1/ai/process", dependencies=[Depends(require_client_auth)])
async def process_ai_gateway(req: GatewayProcessRequest):
    req_hash = compute_prompt_hash(req.task_type, req.category, req.prompt)
    cached = db.get_cached_response(req_hash)
    if cached:
        return cached

    try:
        result = await router.route_and_generate(
            prompt=req.prompt,
            task_type=req.task_type,
        )
    except AllProvidersUnavailableError as exc:
        raise HTTPException(status_code=503, detail=str(exc))

    validation = validate_religious_urdu(
        category=req.category,
        original_arabic=req.original_arabic,
        urdu_text=str(result["urduText"]),
        uncertainty_flag=bool(result.get("uncertaintyFlag", False)),
        uncertainty_reason=str(result.get("uncertaintyReason", "")),
    )
    if not validation.is_valid:
        raise HTTPException(
            status_code=502,
            detail=f"AI output rejected by quality validator: {validation.failure_reason}",
        )

    result["urduText"] = validation.sanitized_urdu
    result["verificationStatus"] = validation.verification_status
    result["reviewNotes"] = validation.review_notes
    db.save_cached_response(req_hash, result, result["providerId"], result["modelName"])
    return result


@app.post("/api/v1/sync/enqueue-missing", dependencies=[Depends(require_client_auth)])
async def enqueue_missing_content(req: EnqueueBatchRequest):
    stats = db.enqueue_missing_batch([item.model_dump() for item in req.items])
    return {
        "status": "accepted",
        "stats": stats,
        "server_time_ms": now_ms(),
    }


@app.get("/api/v1/sync/completed", dependencies=[Depends(require_client_auth)])
async def sync_completed_delta(
    since: int = Query(default=0, ge=0),
    limit: int = Query(default=100, ge=1, le=500),
):
    rows = db.get_completed_delta(since_ms=since, limit=limit)
    next_cursor = max((r["updated_at_ms"] for r in rows), default=since)
    return {
        "items": rows,
        "count": len(rows),
        "next_cursor_ms": next_cursor,
        "has_more": len(rows) >= limit,
        "server_time_ms": now_ms(),
    }


@app.get("/api/v1/admin/status", dependencies=[Depends(require_admin_auth)])
async def admin_system_status():
    return {
        "status": "ok",
        "worker_enabled": WORKER_ENABLED,
        "queue": db.get_queue_summary(),
        "providers": router.get_telemetry_snapshot(),
        "server_time_ms": now_ms(),
    }


@app.post("/api/v1/admin/review", dependencies=[Depends(require_admin_auth)])
async def admin_mark_reviewed(req: HumanReviewRequest):
    updated = db.update_verification_status(
        content_id=req.content_id,
        status=req.verification_status,
        review_notes=req.review_notes,
    )
    if not updated:
        raise HTTPException(status_code=404, detail="Content item not found.")
    return {"status": "updated", "content_id": req.content_id, "verification_status": req.verification_status}
