"""pg_dump / pg_restore round trip into a second database."""
from __future__ import annotations

import os
import re
import subprocess

import pytest

from src import db, reviews

TABLES = ("markets", "commodities", "price_series", "source_observations",
          "review_cases", "review_case_history", "review_audit", "import_batches")

REVIEW_HISTORY_QUERY = """
SELECT history_id, case_id, observation_id, obs_date, market, commodity, price, action,
       actor, action_at, priority, decision, reason, current_case_status, current_decision, audit_id
FROM v_review_history
ORDER BY history_id
"""


@pytest.fixture
def restore_db(test_settings):
    name = test_settings.test_database + "_restore"
    if not re.fullmatch(r"[A-Za-z_][A-Za-z0-9_]*", name):
        pytest.skip("invalid restore database name")
    maintenance = test_settings.admin.for_db("postgres")
    db.run_psql(maintenance, sql=f'DROP DATABASE IF EXISTS "{name}" WITH (FORCE);', settings=test_settings)
    db.run_psql(maintenance, sql=f'CREATE DATABASE "{name}";', settings=test_settings)
    try:
        yield name
    finally:
        db.run_psql(maintenance, sql=f'DROP DATABASE IF EXISTS "{name}" WITH (FORCE);', settings=test_settings)


def test_backup_and_restore_roundtrip(test_settings, restore_db, tmp_path, admin_conn, obs_lookup, review_reset):
    pg_dump = db.find_pg_tool("pg_dump", test_settings)
    pg_restore = db.find_pg_tool("pg_restore", test_settings)
    if not pg_dump or not pg_restore:
        pytest.skip("pg_dump / pg_restore not found on PATH (set PG_BIN in .env)")

    # A resolved case makes the review history query non-trivial.
    obs = obs_lookup("2025-07-15", 472)
    with db.connection(test_settings.reviewer) as conn:
        case = reviews.open_case(conn, obs, "Backup and restore test case", "high", "reviewer_backup")
        reviews.resolve_case(conn, case["case_id"], "Follow up", "Resolution kept in the backup", "reviewer_backup")

    source = test_settings.admin
    target = test_settings.admin.for_db(restore_db)
    dump_file = tmp_path / "emp_test_backup.dump"
    env = os.environ.copy()
    env["PGPASSWORD"] = source.password

    dump = subprocess.run(
        [pg_dump, "-h", source.host, "-p", str(source.port), "-U", source.user, "-d", source.dbname,
         "--format=custom", "--file", str(dump_file)],
        env=env, capture_output=True, text=True,
    )
    assert dump.returncode == 0, dump.stderr
    assert dump_file.exists() and dump_file.stat().st_size > 0

    restore = subprocess.run(
        [pg_restore, "-h", target.host, "-p", str(target.port), "-U", target.user, "-d", target.dbname,
         "--no-owner", "--exit-on-error", str(dump_file)],
        env=env, capture_output=True, text=True,
    )
    assert restore.returncode == 0, restore.stderr

    with db.connection(source) as src_conn, db.connection(target) as dst_conn:
        for table in TABLES:
            src_count = db.fetch_one(src_conn, f"SELECT count(*) AS n FROM {table}")["n"]
            dst_count = db.fetch_one(dst_conn, f"SELECT count(*) AS n FROM {table}")["n"]
            assert src_count == dst_count, f"{table}: source {src_count} != restored {dst_count}"

        src_history = db.fetch_all(src_conn, REVIEW_HISTORY_QUERY)
        dst_history = db.fetch_all(dst_conn, REVIEW_HISTORY_QUERY)
        assert src_history == dst_history
        assert len(src_history) >= 2
        assert any(row["case_id"] == case["case_id"] and row["action"] == "RESOLVED" for row in dst_history)

        # The materialized view is restored with its data as well.
        src_mv = db.fetch_one(src_conn, "SELECT count(*) AS n, sum(observation_count) AS s FROM mv_monthly_price_summary")
        dst_mv = db.fetch_one(dst_conn, "SELECT count(*) AS n, sum(observation_count) AS s FROM mv_monthly_price_summary")
        assert src_mv == dst_mv
