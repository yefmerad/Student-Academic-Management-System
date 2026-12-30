"""Review workflow: file, queue and resolve review cases.

All write operations go through the PostgreSQL functions open_review_case and
resolve_review_case. Review actions never change source_observations.
"""
from __future__ import annotations

from typing import Any

import psycopg

from . import db
from .formatting import format_table

PRIORITIES = ("high", "normal")
DECISIONS = ("Keep", "Follow up", "Insufficient evidence")

QUEUE_COLUMNS = [
    "queue_position", "case_id", "observation_id", "obs_date", "market", "commodity",
    "unit", "priceflag", "price", "priority", "opened_by", "opened_at", "reason",
]

HISTORY_COLUMNS = [
    "history_id", "case_id", "observation_id", "obs_date", "market", "commodity", "price",
    "action", "actor", "action_at", "priority", "decision", "reason", "details",
    "current_case_status", "current_decision", "audit_id",
]


class ReviewInputError(ValueError):
    """Raised for invalid review input before any SQL is sent."""


def _require_text(value: str | None, label: str) -> str:
    if value is None or not str(value).strip():
        raise ReviewInputError(f"{label} is required.")
    return str(value).strip()


def open_case(conn: psycopg.Connection, observation_id: int, reason: str, priority: str,
              opened_by: str, *, commit: bool = True) -> dict[str, Any]:
    """File a review case. Returns the new case, or the existing OPEN case for that observation."""
    if not isinstance(observation_id, int) or observation_id <= 0:
        raise ReviewInputError("observation_id must be a positive integer.")
    reason = _require_text(reason, "reason")
    opened_by = _require_text(opened_by, "reviewer name")
    if priority not in PRIORITIES:
        raise ReviewInputError(f"priority must be one of: {', '.join(PRIORITIES)}.")
    row = db.fetch_one(
        conn,
        "SELECT case_id, created, observation_id, status, priority, opened_by, opened_at, message "
        "FROM open_review_case(%s, %s, %s, %s)",
        (observation_id, reason, priority, opened_by),
    )
    if commit:
        conn.commit()
    return row  # type: ignore[return-value]


def resolve_case(conn: psycopg.Connection, case_id: int, decision: str, reason: str, reviewer: str,
                 *, commit: bool = True) -> dict[str, Any]:
    """Resolve an OPEN case with exactly one decision (Keep / Follow up / Insufficient evidence)."""
    if not isinstance(case_id, int) or case_id <= 0:
        raise ReviewInputError("case_id must be a positive integer.")
    if decision not in DECISIONS:
        raise ReviewInputError(f"decision must be one of: {', '.join(DECISIONS)}.")
    reason = _require_text(reason, "resolution reason")
    reviewer = _require_text(reviewer, "reviewer name")
    row = db.fetch_one(
        conn,
        "SELECT case_id, observation_id, status, decision, resolved_by, resolved_at, audit_id, message "
        "FROM resolve_review_case(%s, %s, %s, %s)",
        (case_id, decision, reason, reviewer),
    )
    if commit:
        conn.commit()
    return row  # type: ignore[return-value]


def open_queue(conn: psycopg.Connection) -> list[dict[str, Any]]:
    """Open cases: high priority first, then the oldest case first within each priority."""
    return db.fetch_all(
        conn,
        "SELECT * FROM v_open_review_queue ORDER BY queue_position",
    )


def review_history(conn: psycopg.Connection, case_id: int | None = None) -> list[dict[str, Any]]:
    """Every OPENED / RESOLVED event, optionally for one case."""
    if case_id is not None:
        return db.fetch_all(
            conn,
            "SELECT * FROM v_review_history WHERE case_id = %s ORDER BY history_id",
            (case_id,),
        )
    return db.fetch_all(conn, "SELECT * FROM v_review_history ORDER BY history_id")


def get_case(conn: psycopg.Connection, case_id: int) -> dict[str, Any] | None:
    return db.fetch_one(
        conn,
        """
        SELECT rc.case_id, rc.observation_id, o.obs_date, o.market, o.commodity, o.unit,
               o.pricetype, o.currency, o.priceflag, o.price, rc.status, rc.priority,
               rc.reason, rc.opened_by, rc.opened_at, rc.resolved_by, rc.resolved_at,
               rc.decision, rc.resolution_reason
        FROM review_cases rc
        JOIN v_price_observations o ON o.observation_id = rc.observation_id
        WHERE rc.case_id = %s
        """,
        (case_id,),
    )


def format_queue(rows: list[dict[str, Any]]) -> str:
    return format_table(QUEUE_COLUMNS, rows)


def format_history(rows: list[dict[str, Any]]) -> str:
    return format_table(HISTORY_COLUMNS, rows)
