"""Review workflow: filing, duplicate open case, queue order, decisions, audit trigger, immutability."""
from __future__ import annotations

from datetime import date
from decimal import Decimal

import psycopg
import pytest

from src import db, group3, reports, reviews
from src.reports import Series
from src.reviews import ReviewInputError

RICE = Series(52, "KG", "Retail", "ETB", "actual")


def _obs(obs_lookup, obs_date: str, market_id: int = 472, origin: str = "wfp") -> int:
    return obs_lookup(obs_date, market_id, origin)


def _price(conn, observation_id: int):
    return db.fetch_one(conn, "SELECT price FROM source_observations WHERE observation_id = %s", (observation_id,))["price"]


def test_open_case_creates_open_case_and_history(test_settings, admin_conn, obs_lookup, review_reset):
    obs = _obs(obs_lookup, "2025-07-15")
    price_before = _price(admin_conn, obs)
    with db.connection(test_settings.reviewer) as conn:
        row = reviews.open_case(conn, obs, "Harar has no qualifying Rice price for July 2025", "high", "reviewer_a")
    assert row["created"] is True
    assert row["status"] == "OPEN"
    assert row["priority"] == "high"
    assert row["observation_id"] == obs
    case_id = row["case_id"]

    case = db.fetch_one(admin_conn, "SELECT * FROM review_cases WHERE case_id = %s", (case_id,))
    assert case["status"] == "OPEN"
    assert case["decision"] is None and case["resolved_at"] is None
    history = db.fetch_all(admin_conn, "SELECT action, actor, priority FROM review_case_history WHERE case_id = %s", (case_id,))
    assert history == [{"action": "OPENED", "actor": "reviewer_a", "priority": "high"}]
    assert db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_audit WHERE case_id = %s", (case_id,))["n"] == 0
    assert _price(admin_conn, obs) == price_before


def test_second_open_case_returns_existing_instead_of_duplicate(test_settings, admin_conn, obs_lookup, review_reset):
    obs = _obs(obs_lookup, "2025-07-15")
    with db.connection(test_settings.reviewer) as conn:
        first = reviews.open_case(conn, obs, "First reason", "normal", "reviewer_a")
        second = reviews.open_case(conn, obs, "Second reason", "high", "reviewer_b")
    assert first["created"] is True
    assert second["created"] is False
    assert second["case_id"] == first["case_id"]
    assert "already exists" in second["message"]
    assert db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_cases WHERE observation_id = %s", (obs,))["n"] == 1
    assert db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_cases WHERE observation_id = %s AND status = 'OPEN'", (obs,))["n"] == 1
    assert db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_case_history WHERE case_id = %s", (first["case_id"],))["n"] == 1


def test_open_case_input_validation(test_settings, obs_lookup, review_reset):
    obs = _obs(obs_lookup, "2025-07-15")
    with db.connection(test_settings.reviewer) as conn:
        with pytest.raises(ReviewInputError):
            reviews.open_case(conn, obs, "reason", "urgent", "reviewer_a")
        with pytest.raises(ReviewInputError):
            reviews.open_case(conn, obs, "   ", "high", "reviewer_a")
        with pytest.raises(ReviewInputError):
            reviews.open_case(conn, obs, "reason", "high", "")
        with pytest.raises(ReviewInputError):
            reviews.open_case(conn, -1, "reason", "high", "reviewer_a")
        with pytest.raises(psycopg.Error):
            reviews.open_case(conn, 999_999_999, "reason", "high", "reviewer_a")


def test_queue_orders_high_priority_first_then_oldest(test_settings, admin_conn, obs_lookup, review_reset):
    obs_ids = {
        "A_normal": _obs(obs_lookup, "2025-03-15", 3075),
        "B_high": _obs(obs_lookup, "2025-04-15", 3075),
        "C_high": _obs(obs_lookup, "2025-05-15", 3075),
        "D_normal": _obs(obs_lookup, "2025-06-15", 3075),
    }
    created = {}
    for name, (obs, priority) in zip(obs_ids, [(obs_ids["A_normal"], "normal"), (obs_ids["B_high"], "high"),
                                               (obs_ids["C_high"], "high"), (obs_ids["D_normal"], "normal")]):
        with db.connection(test_settings.reviewer) as conn:
            created[name] = reviews.open_case(conn, obs, f"Queue test {name}", priority, "reviewer_q")["case_id"]
    with db.connection(test_settings.reviewer) as conn:
        queue = reviews.open_queue(conn)
    assert [q["case_id"] for q in queue] == [created["B_high"], created["C_high"], created["A_normal"], created["D_normal"]]
    assert [q["queue_position"] for q in queue] == [1, 2, 3, 4]
    assert [q["priority_rank"] for q in queue] == [1, 1, 2, 2]
    assert [q["priority"] for q in queue] == ["high", "high", "normal", "normal"]


@pytest.mark.parametrize("decision", ["Keep", "Follow up", "Insufficient evidence"])
def test_resolve_case_with_each_decision(test_settings, admin_conn, obs_lookup, review_reset, decision):
    obs = _obs(obs_lookup, "2025-07-15")
    price_before = _price(admin_conn, obs)
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Case for decision test", "normal", "reviewer_open")
        resolved = reviews.resolve_case(conn, case["case_id"], decision, f"Resolved with {decision}", "reviewer_res")
    assert resolved["status"] == "RESOLVED"
    assert resolved["decision"] == decision
    assert resolved["resolved_by"] == "reviewer_res"
    assert resolved["audit_id"] is not None

    audit = db.fetch_all(admin_conn, "SELECT * FROM review_audit WHERE case_id = %s", (case["case_id"],))
    assert len(audit) == 1
    assert audit[0]["audit_id"] == resolved["audit_id"]
    assert audit[0]["observation_id"] == obs
    assert audit[0]["reviewer"] == "reviewer_res"
    assert audit[0]["decision"] == decision
    assert audit[0]["resolution_reason"] == f"Resolved with {decision}"
    assert audit[0]["audited_at"] is not None

    history = db.fetch_all(admin_conn, "SELECT action, actor, decision FROM review_case_history WHERE case_id = %s ORDER BY history_id", (case["case_id"],))
    assert [(h["action"], h["actor"]) for h in history] == [("OPENED", "reviewer_open"), ("RESOLVED", "reviewer_res")]
    assert history[1]["decision"] == decision
    assert _price(admin_conn, obs) == price_before


def test_resolve_input_validation(test_settings, obs_lookup, review_reset):
    obs = _obs(obs_lookup, "2025-07-15")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Validation case", "normal", "reviewer_open")
        with pytest.raises(ReviewInputError):
            reviews.resolve_case(conn, case["case_id"], "Maybe", "reason", "reviewer_res")
        with pytest.raises(ReviewInputError):
            reviews.resolve_case(conn, case["case_id"], "Keep", "  ", "reviewer_res")
        with pytest.raises(ReviewInputError):
            reviews.resolve_case(conn, case["case_id"], "Keep", "reason", "")
        with pytest.raises(psycopg.Error):
            reviews.resolve_case(conn, 999_999_999, "Keep", "reason", "reviewer_res")


def test_resolving_an_already_resolved_case_is_rejected(test_settings, admin_conn, obs_lookup, review_reset):
    obs = _obs(obs_lookup, "2025-07-15")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Resolve twice test", "normal", "reviewer_open")
        reviews.resolve_case(conn, case["case_id"], "Keep", "First resolution", "reviewer_one")
    with db.connection(test_settings.reviewer) as conn:
        with pytest.raises(psycopg.Error) as excinfo:
            reviews.resolve_case(conn, case["case_id"], "Follow up", "Second resolution", "reviewer_two")
    assert excinfo.value.sqlstate == "55000"
    assert "already resolved" in str(excinfo.value)
    case_row = db.fetch_one(admin_conn, "SELECT * FROM review_cases WHERE case_id = %s", (case["case_id"],))
    assert case_row["status"] == "RESOLVED" and case_row["decision"] == "Keep"
    assert case_row["resolved_by"] == "reviewer_one"
    assert db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_audit WHERE case_id = %s", (case["case_id"],))["n"] == 1
    assert db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_case_history WHERE case_id = %s AND action = 'RESOLVED'", (case["case_id"],))["n"] == 1


def test_resolution_made_outside_the_application_is_audited_by_the_trigger(test_settings, admin_conn, obs_lookup, review_reset):
    obs = _obs(obs_lookup, "2025-07-15")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Direct SQL audit test", "high", "reviewer_open")
    case_id = case["case_id"]
    # No application function: a plain UPDATE as database administrator.
    admin_conn.execute(
        """
        UPDATE review_cases
        SET status = 'RESOLVED', decision = 'Follow up',
            resolution_reason = 'Resolved directly with SQL outside the app',
            resolved_by = 'dba_direct', resolved_at = now()
        WHERE case_id = %s
        """,
        (case_id,),
    )
    audit = db.fetch_all(admin_conn, "SELECT * FROM review_audit WHERE case_id = %s", (case_id,))
    assert len(audit) == 1
    assert audit[0]["reviewer"] == "dba_direct"
    assert audit[0]["decision"] == "Follow up"
    assert audit[0]["resolution_reason"] == "Resolved directly with SQL outside the app"
    history = db.fetch_all(admin_conn, "SELECT action, actor, decision FROM review_case_history WHERE case_id = %s ORDER BY history_id", (case_id,))
    assert [(h["action"], h["actor"], h["decision"]) for h in history] == [
        ("OPENED", "reviewer_open", None), ("RESOLVED", "dba_direct", "Follow up")
    ]


def test_resolved_cases_and_audit_records_are_immutable(test_settings, admin_conn, obs_lookup, review_reset):
    obs = _obs(obs_lookup, "2025-07-15")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Immutability test", "normal", "reviewer_open")
        reviews.resolve_case(conn, case["case_id"], "Keep", "Original decision", "reviewer_res")
    case_id = case["case_id"]

    with pytest.raises(psycopg.Error) as excinfo:
        admin_conn.execute("UPDATE review_audit SET decision = 'Follow up' WHERE case_id = %s", (case_id,))
    assert excinfo.value.sqlstate == "55000"
    with pytest.raises(psycopg.Error):
        admin_conn.execute("DELETE FROM review_audit WHERE case_id = %s", (case_id,))
    with pytest.raises(psycopg.Error):
        admin_conn.execute("DELETE FROM review_case_history WHERE case_id = %s", (case_id,))
    with pytest.raises(psycopg.Error):
        admin_conn.execute("DELETE FROM review_cases WHERE case_id = %s", (case_id,))
    with pytest.raises(psycopg.Error):
        admin_conn.execute(
            "UPDATE review_cases SET decision = 'Follow up' WHERE case_id = %s", (case_id,)
        )
    # Nothing changed.
    assert db.fetch_one(admin_conn, "SELECT decision FROM review_cases WHERE case_id = %s", (case_id,))["decision"] == "Keep"
    assert db.fetch_one(admin_conn, "SELECT decision FROM review_audit WHERE case_id = %s", (case_id,))["decision"] == "Keep"


def test_open_case_cannot_be_edited_while_open(test_settings, admin_conn, obs_lookup, review_reset):
    obs = _obs(obs_lookup, "2025-07-15")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Open case edit guard", "normal", "reviewer_open")
    with pytest.raises(psycopg.Error) as excinfo:
        admin_conn.execute("UPDATE review_cases SET priority = 'high' WHERE case_id = %s", (case["case_id"],))
    assert excinfo.value.sqlstate == "55000"


def test_report_displays_case_status_and_decision(test_settings, analyst_conn, obs_lookup, review_reset):
    # Synthetic February 2030: one observation at each market (equal prices).
    harar_obs = _obs(obs_lookup, "2030-02-15", 3075, origin="test")
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, harar_obs, "Check the equal price in February 2030", "normal", "reviewer_open")
        reviews.resolve_case(conn, case["case_id"], "Follow up", "Confirmed against the source table", "reviewer_res")

    rows = group3.monthly_availability(analyst_conn, year=2030)
    feb = [r for r in rows if r["reporting_month"] == date(2030, 2, 1)][0]
    assert feb["classification"] == "BOTH_MARKETS"
    assert feb["review_case_status"] == "RESOLVED"
    assert feb["review_case_decision"] == "Follow up"

    history = reports.price_history(analyst_conn, 3075, RICE, date(2030, 1, 1), date(2030, 2, 28))
    by_month = {r["month"]: r for r in history}
    assert by_month[date(2030, 1, 1)]["case_status"] is None
    assert by_month[date(2030, 2, 1)]["case_status"] == "RESOLVED"
    assert by_month[date(2030, 2, 1)]["case_decision"] == "Follow up"
    assert by_month[date(2030, 2, 1)]["price"] == Decimal("150.00")

    trace = [r for r in group3.trace(analyst_conn, year=2030) if r["observation_id"] == harar_obs]
    assert len(trace) == 1
    assert trace[0]["case_id"] == case["case_id"]
    assert trace[0]["case_status"] == "RESOLVED"
    assert trace[0]["case_decision"] == "Follow up"
    assert trace[0]["case_resolved_by"] == "reviewer_res"
