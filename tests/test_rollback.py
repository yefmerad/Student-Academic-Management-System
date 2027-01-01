"""A forced failure after a write must roll back the whole resolution transaction."""
from __future__ import annotations

import psycopg
import pytest

from src import db, reviews


def test_forced_failure_rolls_back_resolution_history_and_audit(test_settings, admin_conn, obs_lookup, review_reset):
    obs = obs_lookup("2030-04-15", 472, origin="test")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Rollback test case", "normal", "reviewer_open")
    case_id = case["case_id"]
    price_before = db.fetch_one(admin_conn, "SELECT price FROM source_observations WHERE observation_id = %s", (obs,))["price"]

    conn = db.connect(test_settings.reviewer)
    try:
        row = db.fetch_one(
            conn,
            "SELECT * FROM resolve_review_case(%s, %s, %s, %s)",
            (case_id, "Insufficient evidence", "This resolution must be rolled back", "reviewer_rb"),
        )
        assert row["status"] == "RESOLVED"

        # Inside the uncommitted transaction the resolution and its audit exist.
        inside = db.fetch_one(conn, "SELECT count(*) AS n FROM review_audit WHERE case_id = %s", (case_id,))
        assert inside["n"] == 1

        # Force a failure after the database write.
        with pytest.raises(psycopg.errors.DivisionByZero):
            conn.execute("SELECT 1 / 0")
        conn.rollback()
    finally:
        conn.close()

    case_row = db.fetch_one(admin_conn, "SELECT * FROM review_cases WHERE case_id = %s", (case_id,))
    assert case_row["status"] == "OPEN"
    assert case_row["decision"] is None
    assert case_row["resolved_by"] is None
    assert case_row["resolved_at"] is None
    assert case_row["resolution_reason"] is None
    assert db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_audit WHERE case_id = %s", (case_id,))["n"] == 0
    history = db.fetch_all(admin_conn, "SELECT action FROM review_case_history WHERE case_id = %s ORDER BY history_id", (case_id,))
    assert [h["action"] for h in history] == ["OPENED"]
    after_price = db.fetch_one(admin_conn, "SELECT price FROM source_observations WHERE observation_id = %s", (obs,))["price"]
    assert after_price == price_before


def test_application_level_failure_rolls_back(test_settings, admin_conn, obs_lookup, review_reset):
    """Same rule when the failure happens in Python after the database write."""
    obs = obs_lookup("2030-06-15", 3075, origin="test")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Application rollback test case", "high", "reviewer_open")
    case_id = case["case_id"]

    with db.connection(test_settings.reviewer) as conn:  # autocommit = False
        reviews.resolve_case(conn, case_id, "Keep", "Upload failed afterwards", "reviewer_app", commit=False)
        try:
            raise RuntimeError("Simulated application failure after the database write")
        except RuntimeError:
            conn.rollback()

    case_row = db.fetch_one(admin_conn, "SELECT status, decision FROM review_cases WHERE case_id = %s", (case_id,))
    assert case_row == {"status": "OPEN", "decision": None}
    assert db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_audit WHERE case_id = %s", (case_id,))["n"] == 0
    assert db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_case_history WHERE case_id = %s AND action = 'RESOLVED'", (case_id,))["n"] == 0
