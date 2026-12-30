"""Least-privilege role tests: emp_analyst, emp_reviewer, emp_importer."""
from __future__ import annotations

import psycopg
import pytest

from src import db, reviews


def _denied(conn, sql: str, params=None) -> None:
    with pytest.raises(psycopg.Error) as excinfo:
        conn.execute(sql, params)
    assert excinfo.value.sqlstate == "42501", f"{sql}: {excinfo.value.sqlstate} {excinfo.value}"
    assert "permission denied" in str(excinfo.value).lower()


# ---------------------------------------------------------------------------
# ANALYST
# ---------------------------------------------------------------------------
def test_analyst_can_read_reports_source_and_case_status(analyst_conn, obs_lookup):
    assert db.fetch_one(analyst_conn, "SELECT count(*) AS n FROM source_observations")["n"] >= 66125
    assert len(db.fetch_all(analyst_conn, "SELECT * FROM report_group3_monthly(2025)")) == 12
    assert len(db.fetch_all(analyst_conn, "SELECT * FROM report_price_history(%s, 52, 'KG', 'Retail', 'ETB', 'actual', DATE '2025-01-01', DATE '2025-12-31')", (3075,))) == 12
    analyst_conn.execute("SELECT * FROM v_open_review_queue").fetchall()
    analyst_conn.execute("SELECT status, decision FROM review_cases").fetchall()
    analyst_conn.execute("SELECT * FROM mv_monthly_price_summary LIMIT 1").fetchall()


def test_analyst_cannot_write_reviews(analyst_conn, obs_lookup):
    obs = obs_lookup("2025-07-15", 472)
    _denied(analyst_conn, "INSERT INTO review_cases (observation_id, opened_by, reason, priority) VALUES (%s, 'analyst', 'x', 'high')", (obs,))
    _denied(analyst_conn, "UPDATE review_cases SET priority = 'high' WHERE case_id = 1")
    _denied(analyst_conn, "DELETE FROM review_cases WHERE case_id = 1")
    _denied(analyst_conn, "INSERT INTO review_audit (case_id, observation_id, reviewer, decision, resolution_reason) VALUES (1, %s, 'analyst', 'Keep', 'x')", (obs,))
    _denied(analyst_conn, "UPDATE review_audit SET decision = 'Keep'")
    _denied(analyst_conn, "SELECT * FROM open_review_case(%s, 'x', 'high', 'analyst')", (obs,))
    _denied(analyst_conn, "SELECT * FROM resolve_review_case(1, 'Keep', 'x', 'analyst')")


def test_analyst_cannot_modify_source_observations(analyst_conn, obs_lookup):
    obs = obs_lookup("2025-07-15", 472)
    _denied(analyst_conn, "UPDATE source_observations SET price = 1 WHERE observation_id = %s", (obs,))
    _denied(analyst_conn, "DELETE FROM source_observations WHERE observation_id = %s", (obs,))
    _denied(analyst_conn, "INSERT INTO markets (market_id, market, countryiso3) VALUES (999999, 'X', 'ETH')")
    _denied(analyst_conn, "SELECT refresh_monthly_summary()")


# ---------------------------------------------------------------------------
# REVIEWER
# ---------------------------------------------------------------------------
def test_reviewer_can_file_and_resolve_through_functions_and_read_queue(test_settings, reviewer_conn, admin_conn, obs_lookup, review_reset):
    obs = obs_lookup("2030-03-15", 3075, origin="test")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Reviewer permission test", "high", "reviewer_perm")
        assert case["created"] is True
        assert any(q["case_id"] == case["case_id"] for q in reviews.open_queue(conn))
        resolved = reviews.resolve_case(conn, case["case_id"], "Keep", "Reviewer can resolve through the function", "reviewer_perm")
        assert resolved["status"] == "RESOLVED"
        assert db.fetch_one(conn, "SELECT count(*) AS n FROM review_audit WHERE case_id = %s", (case["case_id"],))["n"] == 1
    # The reviewer can also read the history view.
    assert db.fetch_one(reviewer_conn, "SELECT count(*) AS n FROM v_review_history WHERE case_id = %s", (case["case_id"],))["n"] == 2


def test_reviewer_cannot_change_source_observations(reviewer_conn, obs_lookup):
    obs = obs_lookup("2025-07-15", 472)
    _denied(reviewer_conn, "UPDATE source_observations SET price = 1 WHERE observation_id = %s", (obs,))
    _denied(reviewer_conn, "DELETE FROM source_observations WHERE observation_id = %s", (obs,))
    _denied(reviewer_conn, "INSERT INTO source_observations (source_key, obs_date, market_id, series_id, price, import_batch_id, record_origin) "
                           "SELECT 'TEST:x', DATE '2031-01-01', market_id, series_id, 1, import_batch_id, 'test' FROM source_observations LIMIT 1")
    _denied(reviewer_conn, "UPDATE markets SET market = 'X' WHERE market_id = 472")


def test_reviewer_cannot_alter_audit_records_or_history(reviewer_conn, admin_conn):
    # Make sure at least one audit record exists (uses the admin only to guarantee state).
    any_audit = db.fetch_one(reviewer_conn, "SELECT audit_id FROM review_audit LIMIT 1")
    _denied(reviewer_conn, "UPDATE review_audit SET decision = 'Keep' WHERE audit_id = %s", (any_audit["audit_id"] if any_audit else -1,))
    _denied(reviewer_conn, "DELETE FROM review_audit")
    _denied(reviewer_conn, "INSERT INTO review_audit (case_id, observation_id, reviewer, decision, resolution_reason) VALUES (1, 1, 'x', 'Keep', 'x')")
    _denied(reviewer_conn, "UPDATE review_case_history SET actor = 'x'")
    _denied(reviewer_conn, "DELETE FROM review_case_history")
    _denied(reviewer_conn, "UPDATE review_cases SET status = 'RESOLVED'")
    _denied(reviewer_conn, "INSERT INTO review_cases (observation_id, opened_by, reason, priority) VALUES (1, 'x', 'x', 'high')")
    _denied(reviewer_conn, "DELETE FROM review_cases")


# ---------------------------------------------------------------------------
# IMPORTER
# ---------------------------------------------------------------------------
def test_importer_can_load_source_data_and_refresh_view_but_has_no_review_access(test_settings, importer_conn, admin_conn):
    series_id = db.fetch_one(
        importer_conn,
        "SELECT series_id FROM price_series WHERE commodity_id = 52 AND unit = 'KG' AND pricetype = 'Retail' "
        "AND currency = 'ETB' AND priceflag = 'actual'",
    )["series_id"]
    batch_id = db.fetch_one(importer_conn, "SELECT min(batch_id) AS b FROM import_batches")["b"]
    test_key = "TEST:2031-06-15:3075:52:KG:Retail:ETB:actual"
    try:
        importer_conn.execute(
            """
            INSERT INTO source_observations (source_key, obs_date, market_id, series_id, price, import_batch_id, record_origin)
            VALUES (%s, DATE '2031-06-15', 3075, %s, 55.00, %s, 'test')
            """,
            (test_key, series_id, batch_id),
        )
        message = db.fetch_one(importer_conn, "SELECT refresh_monthly_summary() AS m")["m"]
        assert "Refreshed mv_monthly_price_summary" in message
        mv_row = db.fetch_one(
            admin_conn,
            "SELECT observation_count, avg_price FROM mv_monthly_price_summary "
            "WHERE month = DATE '2031-06-01' AND market_id = 3075 AND record_origin = 'test'",
        )
        assert mv_row == {"observation_count": 1, "avg_price": 55}
    finally:
        admin_conn.execute("DELETE FROM source_observations WHERE source_key = %s", (test_key,))
        db.fetch_one(importer_conn, "SELECT refresh_monthly_summary() AS m")

    # No review access and no destructive rights on source observations.
    _denied(importer_conn, "SELECT * FROM review_cases")
    _denied(importer_conn, "INSERT INTO review_cases (observation_id, opened_by, reason, priority) VALUES (1, 'x', 'x', 'high')")
    _denied(importer_conn, "SELECT * FROM open_review_case(1, 'x', 'high', 'x')")
    _denied(importer_conn, "SELECT * FROM resolve_review_case(1, 'Keep', 'x', 'x')")
    _denied(importer_conn, "UPDATE review_audit SET decision = 'Keep'")
    _denied(importer_conn, "DELETE FROM source_observations")
    _denied(importer_conn, "UPDATE source_observations SET price = 1")
