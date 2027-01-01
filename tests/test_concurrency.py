"""Two concurrent attempts to resolve the same review case."""
from __future__ import annotations

import threading
import time

import psycopg
import pytest

from src import db, reviews


def test_two_concurrent_resolutions_commit_one_resolution_and_one_audit(test_settings, admin_conn, obs_lookup, review_reset):
    obs = obs_lookup("2030-03-15", 3075, origin="test")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Concurrent resolution test", "high", "reviewer_open")
    case_id = case["case_id"]
    assert case["created"] is True

    results: dict[str, dict] = {}
    lock_acquired = threading.Event()

    def worker_a():
        """Resolves the case, holds the row lock for 1 second, then commits."""
        conn = db.connect(test_settings.reviewer)
        try:
            row = db.fetch_one(
                conn,
                "SELECT * FROM resolve_review_case(%s, %s, %s, %s)",
                (case_id, "Keep", "Concurrency winner A", "reviewer_a"),
            )
            results["A"] = {"ok": True, "row": row}
            lock_acquired.set()
            time.sleep(1.0)
            conn.commit()
        except psycopg.Error as exc:  # pragma: no cover - A should win
            conn.rollback()
            results["A"] = {"ok": False, "error": exc}
        finally:
            conn.close()

    def worker_b():
        """Starts 0.3 s after A holds the lock and must block until A commits."""
        assert lock_acquired.wait(timeout=5)
        time.sleep(0.3)
        conn = db.connect(test_settings.reviewer)
        started = time.perf_counter()
        try:
            row = db.fetch_one(
                conn,
                "SELECT * FROM resolve_review_case(%s, %s, %s, %s)",
                (case_id, "Follow up", "Concurrency loser B", "reviewer_b"),
            )
            conn.commit()
            results["B"] = {"ok": True, "row": row, "elapsed": time.perf_counter() - started}
        except psycopg.Error as exc:
            conn.rollback()
            results["B"] = {"ok": False, "error": exc, "elapsed": time.perf_counter() - started}
        finally:
            conn.close()

    ta = threading.Thread(target=worker_a)
    tb = threading.Thread(target=worker_b)
    ta.start()
    tb.start()
    ta.join(timeout=15)
    tb.join(timeout=15)
    assert not ta.is_alive() and not tb.is_alive()

    # Exactly one resolution committed.
    assert results["A"]["ok"] is True
    assert results["B"]["ok"] is False
    error_b = results["B"]["error"]
    assert error_b.sqlstate == "55000"
    assert "already resolved" in str(error_b)

    # B was blocked on A's row lock: it waited until A committed (about 0.7 s).
    assert results["B"]["elapsed"] >= 0.5

    # Database state: one resolution, one audit record, correct winner.
    case_row = db.fetch_one(admin_conn, "SELECT * FROM review_cases WHERE case_id = %s", (case_id,))
    assert case_row["status"] == "RESOLVED"
    assert case_row["decision"] == "Keep"
    assert case_row["resolved_by"] == "reviewer_a"
    audits = db.fetch_all(admin_conn, "SELECT * FROM review_audit WHERE case_id = %s", (case_id,))
    assert len(audits) == 1
    assert audits[0]["reviewer"] == "reviewer_a"
    assert audits[0]["decision"] == "Keep"
    assert audits[0]["resolution_reason"] == "Concurrency winner A"
    resolved_events = db.fetch_all(
        admin_conn, "SELECT * FROM review_case_history WHERE case_id = %s AND action = 'RESOLVED'", (case_id,)
    )
    assert len(resolved_events) == 1
    assert resolved_events[0]["actor"] == "reviewer_a"
