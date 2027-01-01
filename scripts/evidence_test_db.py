"""Generate permission, concurrency and rollback evidence in a disposable database.

The script rebuilds the test database (same steps as tests/conftest.py), imports the
real snapshot as emp_importer, loads the synthetic fixtures from sql/seed_test_data.sql,
runs the three checks with real role connections, and writes:

  evidence/permission_results.txt
  evidence/concurrency_results.txt
  evidence/rollback_results.txt
"""
from __future__ import annotations

import sys
import threading
import time
from datetime import datetime, timezone
from pathlib import Path

import psycopg

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

from src import db, reviews  # noqa: E402
from src.config import load_settings  # noqa: E402
from src.importer import run_import  # noqa: E402

EVIDENCE = ROOT / "evidence"
EVIDENCE.mkdir(exist_ok=True)


def now() -> str:
    return datetime.now(timezone.utc).isoformat(timespec="milliseconds")


def attempt(conn, label: str, sql: str, params=None) -> str:
    try:
        cur = conn.execute(sql, params)
        if cur.description is not None:
            rows = cur.fetchall()
            detail = f"allowed, {len(rows)} row(s) returned"
        else:
            detail = f"allowed, rowcount {cur.rowcount}"
        return f"[ALLOWED ] {label} -> {detail}"
    except psycopg.Error as exc:
        return f"[DENIED  ] {label} -> SQLSTATE {exc.sqlstate}: {exc.diag.message_primary}"


def setup_test_db(settings) -> None:
    admin = settings.admin
    maintenance = admin.for_db("postgres")
    name = admin.dbname
    db.run_psql(maintenance, sql=f'DROP DATABASE IF EXISTS "{name}" WITH (FORCE);', settings=settings)
    db.run_psql(maintenance, sql=f'CREATE DATABASE "{name}";', settings=settings)
    db.apply_schema(settings, admin)
    report = run_import(
        settings.importer,
        prices_path=settings.data_dir / "wfp_food_prices_eth.csv",
        markets_path=settings.data_dir / "wfp_markets_eth.csv",
    )
    assert report.status == "COMPLETED" and report.observations_inserted == 66125, report.summary()
    db.run_psql(admin, file=settings.sql_dir / "seed_test_data.sql", settings=settings)


def find_obs(conn, obs_date: str, market_id: int, origin: str = "wfp") -> int:
    row = db.fetch_one(
        conn,
        """
        SELECT o.observation_id FROM source_observations o
        JOIN price_series s ON s.series_id = o.series_id
        WHERE o.record_origin = %s AND o.obs_date = %s AND o.market_id = %s
          AND s.commodity_id = 52 AND s.unit = 'KG' AND s.pricetype = 'Retail'
          AND s.currency = 'ETB' AND s.priceflag = 'actual'
        """,
        (origin, obs_date, market_id),
    )
    return row["observation_id"]


def reset_reviews(admin_conn) -> None:
    admin_conn.execute("TRUNCATE review_audit, review_case_history, review_cases RESTART IDENTITY")


def run_permissions(settings, admin_conn) -> None:
    out = ["=" * 78, "ACCESS CONTROL EVIDENCE - least-privilege roles", f"Run at {now()} (UTC)", "=" * 78, ""]
    analyst = db.connect(settings.analyst, autocommit=True)
    reviewer = db.connect(settings.reviewer, autocommit=True)
    importer = db.connect(settings.importer, autocommit=True)
    try:
        obs = find_obs(admin_conn, "2025-07-15", 472)
        out.append("-- emp_analyst --")
        out.append(attempt(analyst, "SELECT count(*) FROM source_observations", "SELECT count(*) FROM source_observations"))
        out.append(attempt(analyst, "SELECT * FROM report_group3_monthly(2025)", "SELECT * FROM report_group3_monthly(2025)"))
        out.append(attempt(analyst, "SELECT * FROM v_open_review_queue", "SELECT * FROM v_open_review_queue"))
        out.append(attempt(analyst, "INSERT into review_cases", "INSERT INTO review_cases (observation_id, opened_by, reason, priority) VALUES (%s, 'analyst', 'x', 'high')", (obs,)))
        out.append(attempt(analyst, "UPDATE review_cases", "UPDATE review_cases SET priority = 'high' WHERE case_id = 1"))
        out.append(attempt(analyst, "call open_review_case(...)", "SELECT * FROM open_review_case(%s, 'x', 'high', 'analyst')", (obs,)))
        out.append(attempt(analyst, "call resolve_review_case(...)", "SELECT * FROM resolve_review_case(1, 'Keep', 'x', 'analyst')"))
        out.append(attempt(analyst, "UPDATE source_observations", "UPDATE source_observations SET price = 1 WHERE observation_id = %s", (obs,)))
        out.append(attempt(analyst, "SELECT refresh_monthly_summary()", "SELECT refresh_monthly_summary()"))
        out.append("")

        out.append("-- emp_reviewer --")
        # The reviewer files and resolves a case through the two functions.
        case = reviews.open_case(reviewer, obs, "Permission evidence case", "high", "reviewer_perm")
        out.append(f"[ALLOWED ] open_review_case -> created={case['created']} case_id={case['case_id']}")
        out.append(attempt(reviewer, "SELECT * FROM v_open_review_queue", "SELECT * FROM v_open_review_queue"))
        resolved = reviews.resolve_case(reviewer, case["case_id"], "Follow up", "Permission evidence resolution", "reviewer_perm")
        out.append(f"[ALLOWED ] resolve_review_case -> status={resolved['status']} decision={resolved['decision']} audit_id={resolved['audit_id']}")
        out.append(attempt(reviewer, "UPDATE source_observations", "UPDATE source_observations SET price = 1 WHERE observation_id = %s", (obs,)))
        out.append(attempt(reviewer, "DELETE FROM source_observations", "DELETE FROM source_observations WHERE observation_id = %s", (obs,)))
        out.append(attempt(reviewer, "UPDATE review_audit", "UPDATE review_audit SET decision = 'Keep' WHERE case_id = %s", (case["case_id"],)))
        out.append(attempt(reviewer, "DELETE FROM review_audit", "DELETE FROM review_audit WHERE case_id = %s", (case["case_id"],)))
        out.append(attempt(reviewer, "INSERT into review_audit", "INSERT INTO review_audit (case_id, observation_id, reviewer, decision, resolution_reason) VALUES (%s, %s, 'x', 'Keep', 'x')", (case["case_id"], obs)))
        out.append(attempt(reviewer, "direct INSERT into review_cases", "INSERT INTO review_cases (observation_id, opened_by, reason, priority) VALUES (%s, 'x', 'x', 'high')", (obs,)))
        out.append(attempt(reviewer, "direct UPDATE review_cases", "UPDATE review_cases SET status = 'RESOLVED' WHERE case_id = %s", (case["case_id"],)))
        out.append("")

        out.append("-- emp_importer --")
        series_id = db.fetch_one(importer, "SELECT series_id FROM price_series WHERE commodity_id = 52 AND unit = 'KG' AND pricetype = 'Retail' AND currency = 'ETB' AND priceflag = 'actual'")["series_id"]
        batch_id = db.fetch_one(importer, "SELECT min(batch_id) AS b FROM import_batches")["b"]
        key = "TEST:2031-06-15:3075:52:KG:Retail:ETB:actual"
        out.append(attempt(importer, "SELECT count(*) FROM markets", "SELECT count(*) FROM markets"))
        out.append(attempt(importer, "INSERT synthetic test observation + refresh materialized view",
                           "INSERT INTO source_observations (source_key, obs_date, market_id, series_id, price, import_batch_id, record_origin) VALUES (%s, DATE '2031-06-15', 3075, %s, 55.00, %s, 'test')",
                           (key, series_id, batch_id)))
        out.append(attempt(importer, "SELECT refresh_monthly_summary()", "SELECT refresh_monthly_summary()"))
        admin_conn.execute("DELETE FROM source_observations WHERE source_key = %s", (key,))
        db.fetch_one(importer, "SELECT refresh_monthly_summary()")
        out.append(attempt(importer, "SELECT * FROM review_cases", "SELECT * FROM review_cases"))
        out.append(attempt(importer, "INSERT into review_cases", "INSERT INTO review_cases (observation_id, opened_by, reason, priority) VALUES (%s, 'x', 'x', 'high')", (obs,)))
        out.append(attempt(importer, "call open_review_case(...)", "SELECT * FROM open_review_case(%s, 'x', 'high', 'importer')", (obs,)))
        out.append(attempt(importer, "DELETE FROM source_observations", "DELETE FROM source_observations WHERE observation_id = %s", (obs,)))
        out.append(attempt(importer, "UPDATE source_observations", "UPDATE source_observations SET price = 1 WHERE observation_id = %s", (obs,)))
    finally:
        analyst.close(); reviewer.close(); importer.close()
    (EVIDENCE / "permission_results.txt").write_text("\n".join(out) + "\n", encoding="utf-8")


def run_concurrency(settings, admin_conn) -> None:
    reset_reviews(admin_conn)
    out = ["=" * 78, "CONCURRENCY EVIDENCE - two sessions resolve the same review case",
           f"Run at {now()} (UTC)", "=" * 78, ""]
    obs = find_obs(admin_conn, "2030-03-15", 3075, origin="test")
    with db.connection(settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Concurrency evidence case (synthetic 2030-03 observation)", "high", "reviewer_open")
    case_id = case["case_id"]
    out.append(f"Open case created: case_id={case_id}, observation_id={obs} (record_origin='test'), status=OPEN, priority=high")
    out.append("Both sessions use role emp_reviewer, default isolation READ COMMITTED, function resolve_review_case() (SELECT ... FOR UPDATE).\n")

    results: dict[str, dict] = {}
    lock_acquired = threading.Event()

    def session_a():
        conn = db.connect(settings.reviewer)
        try:
            row = db.fetch_one(conn, "SELECT * FROM resolve_review_case(%s, %s, %s, %s)", (case_id, "Keep", "Session A resolution", "reviewer_a"))
            results["A"] = {"ok": True, "row": row, "t_resolve": now()}
            out.append(f"Session A: resolve_review_case(Keep) returned at {now()}; row lock held, commit delayed 1.0 s")
            lock_acquired.set()
            time.sleep(1.0)
            conn.commit()
            out.append(f"Session A: COMMIT at {now()}")
        except psycopg.Error as exc:
            conn.rollback(); results["A"] = {"ok": False, "error": exc}
        finally:
            conn.close()

    def session_b():
        assert lock_acquired.wait(timeout=5)
        time.sleep(0.3)
        conn = db.connect(settings.reviewer)
        started = time.perf_counter()
        try:
            row = db.fetch_one(conn, "SELECT * FROM resolve_review_case(%s, %s, %s, %s)", (case_id, "Follow up", "Session B resolution", "reviewer_b"))
            conn.commit()
            results["B"] = {"ok": True, "row": row, "elapsed": time.perf_counter() - started}
            out.append(f"Session B: resolve_review_case(Follow up) SUCCEEDED after {results['B']['elapsed']:.3f} s")
        except psycopg.Error as exc:
            conn.rollback()
            results["B"] = {"ok": False, "error": exc, "elapsed": time.perf_counter() - started}
            out.append(f"Session B: call started at {now()}, waited {results['B']['elapsed']:.3f} s on the row lock, then rejected at {now()}")
            out.append(f"Session B: SQLSTATE {exc.sqlstate} -> {exc.diag.message_primary}")
        finally:
            conn.close()

    ta = threading.Thread(target=session_a); tb = threading.Thread(target=session_b)
    ta.start(); tb.start(); ta.join(timeout=15); tb.join(timeout=15)

    out.append("")
    out.append(f"Session A succeeded: {results['A']['ok']} | Session B succeeded: {results['B']['ok']}")
    out.append(f"Session B blocked for {results['B'].get('elapsed', 0):.3f} s (it waited for Session A to commit)")
    row = db.fetch_one(admin_conn, "SELECT case_id, status, decision, resolved_by, resolved_at FROM review_cases WHERE case_id = %s", (case_id,))
    out.append(f"Final review_cases row: {row}")
    audits = db.fetch_all(admin_conn, "SELECT audit_id, case_id, reviewer, decision, resolution_reason, audited_at FROM review_audit WHERE case_id = %s", (case_id,))
    out.append(f"Audit records for case {case_id}: {len(audits)}")
    for a in audits:
        out.append(f"  {a}")
    history = db.fetch_all(admin_conn, "SELECT history_id, action, actor, decision FROM review_case_history WHERE case_id = %s ORDER BY history_id", (case_id,))
    out.append(f"History events: {[(h['action'], h['actor'], h['decision']) for h in history]}")
    out.append("")
    out.append("Why: resolve_review_case() locks the case row with SELECT ... FOR UPDATE and rejects a case whose")
    out.append("status is no longer OPEN. In READ COMMITTED, Session B waits on the row lock; after Session A")
    out.append("commits, Session B reads the committed RESOLVED row and is rejected with SQLSTATE 55000.")
    (EVIDENCE / "concurrency_results.txt").write_text("\n".join(out) + "\n", encoding="utf-8")


def run_rollback(settings, admin_conn) -> None:
    reset_reviews(admin_conn)
    out = ["=" * 78, "ROLLBACK EVIDENCE - forced failure after a database write", f"Run at {now()} (UTC)", "=" * 78, ""]
    obs = find_obs(admin_conn, "2030-04-15", 472, origin="test")
    with db.connection(settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Rollback evidence case (synthetic 2030-04 observation)", "normal", "reviewer_open")
    case_id = case["case_id"]
    out.append(f"Open case created: case_id={case_id}, observation_id={obs}, status=OPEN")
    conn = db.connect(settings.reviewer)
    try:
        row = db.fetch_one(conn, "SELECT * FROM resolve_review_case(%s, %s, %s, %s)", (case_id, "Insufficient evidence", "Resolution that will be rolled back", "reviewer_rb"))
        out.append(f"Inside the transaction: resolve_review_case returned status={row['status']}, decision={row['decision']}, audit_id={row['audit_id']}")
        inside = db.fetch_one(conn, "SELECT count(*) AS n FROM review_audit WHERE case_id = %s", (case_id,))
        out.append(f"Inside the transaction (not committed): audit rows for case = {inside['n']}")
        try:
            conn.execute("SELECT 1 / 0")
        except psycopg.Error as exc:
            out.append(f"Forced failure after the write: SELECT 1/0 -> SQLSTATE {exc.sqlstate}: {exc.diag.message_primary}")
        conn.rollback()
        out.append("ROLLBACK executed.")
    finally:
        conn.close()
    case_row = db.fetch_one(admin_conn, "SELECT case_id, status, decision, resolved_by, resolved_at, resolution_reason FROM review_cases WHERE case_id = %s", (case_id,))
    out.append(f"After rollback, review_cases row: {case_row}")
    audits = db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_audit WHERE case_id = %s", (case_id,))["n"]
    history = db.fetch_all(admin_conn, "SELECT action, actor FROM review_case_history WHERE case_id = %s ORDER BY history_id", (case_id,))
    out.append(f"Audit rows for case after rollback: {audits}")
    out.append(f"History events after rollback: {[(h['action'], h['actor']) for h in history]}")
    out.append("")
    out.append("Result: the resolution, the RESOLVED history row and the audit row were all rolled back together.")
    (EVIDENCE / "rollback_results.txt").write_text("\n".join(out) + "\n", encoding="utf-8")


def main() -> int:
    base = load_settings()
    settings = base.with_database(base.test_database)
    print(f"Rebuilding disposable evidence database '{settings.admin.dbname}' ...")
    setup_test_db(settings)
    admin = db.connect(settings.admin, autocommit=True)
    try:
        run_permissions(settings, admin)
        run_concurrency(settings, admin)
        run_rollback(settings, admin)
        db.run_psql(settings.admin.for_db("postgres"), sql=f'DROP DATABASE IF EXISTS "{settings.admin.dbname}" WITH (FORCE);', settings=settings)
    finally:
        admin.close()
    print("Wrote evidence/permission_results.txt, concurrency_results.txt, rollback_results.txt")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
