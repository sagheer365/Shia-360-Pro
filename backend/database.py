"""
Centralized Content Database & Incremental Sync Store (SQLite, parameterized queries).

Stores validated Urdu translations, Quran Tafseer, background job queues with
deduplication & exponential retry scheduling, SHA-256 request cache, and
per-provider daily/monthly cost & usage telemetry.
"""

from __future__ import annotations

import hashlib
import json
import os
import sqlite3
import threading
import time
from datetime import datetime, timezone
from typing import Any, Dict, List, Optional


DEFAULT_DB_PATH = os.getenv("SHIA_CENTRAL_DB_PATH", "shia_central_content.db")


def now_ms() -> int:
    return int(time.time() * 1000)


def day_period_key() -> str:
    return "DAY:" + datetime.now(timezone.utc).strftime("%Y-%m-%d")


def month_period_key() -> str:
    return "MONTH:" + datetime.now(timezone.utc).strftime("%Y-%m")


def compute_prompt_hash(task_type: str, category: str, text: str) -> str:
    h = hashlib.sha256()
    h.update(f"{task_type}|{category}|".encode("utf-8"))
    h.update(text.strip().encode("utf-8"))
    return h.hexdigest()


class CentralContentDatabase:
    def __init__(self, db_path: str = DEFAULT_DB_PATH) -> None:
        self.db_path = db_path
        self._lock = threading.RLock()
        self._init_schema()

    def _connect(self) -> sqlite3.Connection:
        conn = sqlite3.connect(self.db_path, timeout=30.0)
        conn.row_factory = sqlite3.Row
        conn.execute("PRAGMA journal_mode=WAL;")
        conn.execute("PRAGMA synchronous=NORMAL;")
        return conn

    def _init_schema(self) -> None:
        with self._lock, self._connect() as conn:
            conn.executescript(
                """
                CREATE TABLE IF NOT EXISTS completed_content (
                    content_id TEXT PRIMARY KEY,
                    parent_id TEXT NOT NULL,
                    item_index INTEGER NOT NULL DEFAULT 0,
                    category TEXT NOT NULL,
                    title_en TEXT NOT NULL,
                    title_ur TEXT NOT NULL DEFAULT '',
                    surah_number INTEGER NOT NULL DEFAULT 0,
                    ayah_number INTEGER NOT NULL DEFAULT 0,
                    original_arabic TEXT NOT NULL,
                    english_translation TEXT NOT NULL DEFAULT '',
                    urdu_translation TEXT NOT NULL DEFAULT '',
                    urdu_tafseer TEXT NOT NULL DEFAULT '',
                    ai_provider TEXT NOT NULL,
                    model_name TEXT NOT NULL,
                    source_references TEXT NOT NULL DEFAULT '',
                    verification_status TEXT NOT NULL DEFAULT 'AI_GENERATED',
                    review_notes TEXT NOT NULL DEFAULT '',
                    updated_at_ms INTEGER NOT NULL
                );
                CREATE INDEX IF NOT EXISTS idx_completed_updated
                    ON completed_content(updated_at_ms ASC);
                CREATE INDEX IF NOT EXISTS idx_completed_category
                    ON completed_content(category);

                CREATE TABLE IF NOT EXISTS translation_jobs (
                    content_id TEXT PRIMARY KEY,
                    parent_id TEXT NOT NULL,
                    item_index INTEGER NOT NULL DEFAULT 0,
                    category TEXT NOT NULL,
                    sequence_order INTEGER NOT NULL DEFAULT 100000,
                    title_en TEXT NOT NULL,
                    title_ur TEXT NOT NULL DEFAULT '',
                    surah_number INTEGER NOT NULL DEFAULT 0,
                    ayah_number INTEGER NOT NULL DEFAULT 0,
                    original_arabic TEXT NOT NULL,
                    existing_english TEXT NOT NULL DEFAULT '',
                    existing_urdu TEXT NOT NULL DEFAULT '',
                    status TEXT NOT NULL DEFAULT 'PENDING',
                    retry_count INTEGER NOT NULL DEFAULT 0,
                    next_retry_at_ms INTEGER NOT NULL DEFAULT 0,
                    last_error TEXT NOT NULL DEFAULT '',
                    updated_at_ms INTEGER NOT NULL
                );
                CREATE INDEX IF NOT EXISTS idx_jobs_sched
                    ON translation_jobs(status, next_retry_at_ms, sequence_order);

                CREATE TABLE IF NOT EXISTS request_cache (
                    request_hash TEXT PRIMARY KEY,
                    response_json TEXT NOT NULL,
                    provider_id TEXT NOT NULL,
                    model_name TEXT NOT NULL,
                    created_at_ms INTEGER NOT NULL
                );

                CREATE TABLE IF NOT EXISTS provider_usage_costs (
                    period_key TEXT NOT NULL,
                    provider_id TEXT NOT NULL,
                    request_count INTEGER NOT NULL DEFAULT 0,
                    estimated_tokens INTEGER NOT NULL DEFAULT 0,
                    estimated_cost_usd REAL NOT NULL DEFAULT 0.0,
                    updated_at_ms INTEGER NOT NULL,
                    PRIMARY KEY (period_key, provider_id)
                );
                """
            )

    def recover_interrupted_jobs(self) -> int:
        ts = now_ms()
        with self._lock, self._connect() as conn:
            cur = conn.execute(
                """
                UPDATE translation_jobs
                SET status = 'PENDING', next_retry_at_ms = 0, updated_at_ms = ?
                WHERE status = 'PROCESSING'
                """,
                (ts,),
            )
            return cur.rowcount

    def get_cached_response(self, request_hash: str) -> Optional[Dict[str, Any]]:
        with self._lock, self._connect() as conn:
            row = conn.execute(
                "SELECT response_json, provider_id, model_name FROM request_cache WHERE request_hash = ?",
                (request_hash,),
            ).fetchone()
            if not row:
                return None
            data = json.loads(row["response_json"])
            data["providerId"] = row["provider_id"]
            data["modelName"] = row["model_name"]
            data["cached"] = True
            return data

    def save_cached_response(
        self,
        request_hash: str,
        payload: Dict[str, Any],
        provider_id: str,
        model_name: str,
    ) -> None:
        ts = now_ms()
        with self._lock, self._connect() as conn:
            conn.execute(
                """
                INSERT OR REPLACE INTO request_cache
                (request_hash, response_json, provider_id, model_name, created_at_ms)
                VALUES (?, ?, ?, ?, ?)
                """,
                (request_hash, json.dumps(payload, ensure_ascii=False), provider_id, model_name, ts),
            )

    def enqueue_missing_batch(self, items: List[Dict[str, Any]]) -> Dict[str, int]:
        ts = now_ms()
        enqueued = 0
        already_completed = 0
        already_queued = 0

        with self._lock, self._connect() as conn:
            for item in items:
                cid = item["content_id"].strip()
                if not cid:
                    continue
                done = conn.execute(
                    "SELECT 1 FROM completed_content WHERE content_id = ?",
                    (cid,),
                ).fetchone()
                if done:
                    already_completed += 1
                    continue

                exists = conn.execute(
                    "SELECT 1 FROM translation_jobs WHERE content_id = ?",
                    (cid,),
                ).fetchone()
                if exists:
                    already_queued += 1
                    continue

                conn.execute(
                    """
                    INSERT INTO translation_jobs (
                        content_id, parent_id, item_index, category, sequence_order,
                        title_en, title_ur, surah_number, ayah_number,
                        original_arabic, existing_english, existing_urdu,
                        status, retry_count, next_retry_at_ms, last_error, updated_at_ms
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', 0, 0, '', ?)
                    """,
                    (
                        cid,
                        item.get("parent_id", cid),
                        int(item.get("item_index", 0)),
                        item["category"],
                        int(item.get("sequence_order", 100000)),
                        item["title_en"],
                        item.get("title_ur", ""),
                        int(item.get("surah_number", 0)),
                        int(item.get("ayah_number", 0)),
                        item["original_arabic"],
                        item.get("existing_english", ""),
                        item.get("existing_urdu", ""),
                        ts,
                    ),
                )
                enqueued += 1

        return {
            "enqueued": enqueued,
            "already_completed": already_completed,
            "already_queued": already_queued,
        }

    def claim_next_due_job(self) -> Optional[Dict[str, Any]]:
        ts = now_ms()
        with self._lock, self._connect() as conn:
            row = conn.execute(
                """
                SELECT * FROM translation_jobs
                WHERE (status = 'PENDING' OR (status = 'FAILED' AND retry_count < 8))
                  AND next_retry_at_ms <= ?
                ORDER BY sequence_order ASC, updated_at_ms ASC
                LIMIT 1
                """,
                (ts,),
            ).fetchone()
            if not row:
                return None

            conn.execute(
                """
                UPDATE translation_jobs
                SET status = 'PROCESSING', updated_at_ms = ?
                WHERE content_id = ?
                """,
                (ts, row["content_id"]),
            )
            return dict(row)

    def complete_job_and_store_content(
        self,
        job: Dict[str, Any],
        urdu_translation: str,
        urdu_tafseer: str,
        provider_id: str,
        model_name: str,
        source_references: str,
        verification_status: str,
        review_notes: str,
    ) -> None:
        ts = now_ms()
        with self._lock, self._connect() as conn:
            conn.execute(
                """
                INSERT OR REPLACE INTO completed_content (
                    content_id, parent_id, item_index, category,
                    title_en, title_ur, surah_number, ayah_number,
                    original_arabic, english_translation,
                    urdu_translation, urdu_tafseer,
                    ai_provider, model_name, source_references,
                    verification_status, review_notes, updated_at_ms
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    job["content_id"],
                    job["parent_id"],
                    int(job["item_index"]),
                    job["category"],
                    job["title_en"],
                    job["title_ur"],
                    int(job["surah_number"]),
                    int(job["ayah_number"]),
                    job["original_arabic"],
                    job["existing_english"],
                    urdu_translation,
                    urdu_tafseer,
                    provider_id,
                    model_name,
                    source_references,
                    verification_status,
                    review_notes,
                    ts,
                ),
            )
            conn.execute(
                """
                UPDATE translation_jobs
                SET status = 'COMPLETED', last_error = '', next_retry_at_ms = 0, updated_at_ms = ?
                WHERE content_id = ?
                """,
                (ts, job["content_id"]),
            )

    def schedule_job_retry(self, content_id: str, error_msg: str, retry_count: int) -> None:
        ts = now_ms()
        # Exponential backoff capped at 30 minutes
        backoff_sec = min(1800, 15 * (2 ** min(retry_count, 7)))
        next_try = ts + backoff_sec * 1000
        with self._lock, self._connect() as conn:
            conn.execute(
                """
                UPDATE translation_jobs
                SET status = 'FAILED',
                    retry_count = ?,
                    next_retry_at_ms = ?,
                    last_error = ?,
                    updated_at_ms = ?
                WHERE content_id = ?
                """,
                (retry_count, next_try, error_msg[:500], ts, content_id),
            )

    def get_completed_delta(self, since_ms: int, limit: int = 100) -> List[Dict[str, Any]]:
        safe_limit = max(1, min(limit, 500))
        with self._lock, self._connect() as conn:
            rows = conn.execute(
                """
                SELECT * FROM completed_content
                WHERE updated_at_ms > ?
                ORDER BY updated_at_ms ASC
                LIMIT ?
                """,
                (since_ms, safe_limit),
            ).fetchall()
            return [dict(r) for r in rows]

    def update_verification_status(
        self, content_id: str, status: str, review_notes: str = ""
    ) -> bool:
        ts = now_ms()
        with self._lock, self._connect() as conn:
            cur = conn.execute(
                """
                UPDATE completed_content
                SET verification_status = ?, review_notes = ?, updated_at_ms = ?
                WHERE content_id = ?
                """,
                (status, review_notes[:500], ts, content_id),
            )
            return cur.rowcount > 0

    def record_provider_usage(
        self,
        provider_id: str,
        estimated_tokens: int,
        estimated_cost_usd: float,
    ) -> None:
        ts = now_ms()
        with self._lock, self._connect() as conn:
            for period in (day_period_key(), month_period_key()):
                conn.execute(
                    """
                    INSERT INTO provider_usage_costs
                    (period_key, provider_id, request_count, estimated_tokens, estimated_cost_usd, updated_at_ms)
                    VALUES (?, ?, 1, ?, ?, ?)
                    ON CONFLICT(period_key, provider_id) DO UPDATE SET
                        request_count = request_count + 1,
                        estimated_tokens = estimated_tokens + excluded.estimated_tokens,
                        estimated_cost_usd = estimated_cost_usd + excluded.estimated_cost_usd,
                        updated_at_ms = excluded.updated_at_ms
                    """,
                    (period, provider_id, estimated_tokens, estimated_cost_usd, ts),
                )

    def get_provider_usage(self, provider_id: str) -> Dict[str, Any]:
        with self._lock, self._connect() as conn:
            day_row = conn.execute(
                "SELECT request_count, estimated_tokens, estimated_cost_usd FROM provider_usage_costs WHERE period_key = ? AND provider_id = ?",
                (day_period_key(), provider_id),
            ).fetchone()
            month_row = conn.execute(
                "SELECT request_count, estimated_tokens, estimated_cost_usd FROM provider_usage_costs WHERE period_key = ? AND provider_id = ?",
                (month_period_key(), provider_id),
            ).fetchone()
            return {
                "daily_requests": day_row["request_count"] if day_row else 0,
                "daily_tokens": day_row["estimated_tokens"] if day_row else 0,
                "daily_cost_usd": round(day_row["estimated_cost_usd"], 6) if day_row else 0.0,
                "monthly_requests": month_row["request_count"] if month_row else 0,
                "monthly_tokens": month_row["estimated_tokens"] if month_row else 0,
                "monthly_cost_usd": round(month_row["estimated_cost_usd"], 6) if month_row else 0.0,
            }

    def get_queue_summary(self) -> Dict[str, Any]:
        with self._lock, self._connect() as conn:
            job_rows = conn.execute(
                "SELECT status, COUNT(*) AS cnt FROM translation_jobs GROUP BY status"
            ).fetchall()
            counts = {r["status"]: r["cnt"] for r in job_rows}
            total_completed = conn.execute("SELECT COUNT(*) FROM completed_content").fetchone()[0]
            needs_review = conn.execute(
                "SELECT COUNT(*) FROM completed_content WHERE verification_status = 'AI_GENERATED'"
            ).fetchone()[0]
            cache_entries = conn.execute("SELECT COUNT(*) FROM request_cache").fetchone()[0]
            return {
                "completed_library_items": total_completed,
                "needs_human_review": needs_review,
                "jobs_pending": counts.get("PENDING", 0),
                "jobs_processing": counts.get("PROCESSING", 0),
                "jobs_completed": counts.get("COMPLETED", 0),
                "jobs_failed_retrying": counts.get("FAILED", 0),
                "cached_responses": cache_entries,
            }
