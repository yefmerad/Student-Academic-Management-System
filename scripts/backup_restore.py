"""Backup (pg_dump) and restore (pg_restore) verification against the real database.

1. pg_dump the populated main database in custom format to backups/.
2. Create a second database <PGDATABASE>_restore.
3. pg_restore the backup into the second database.
4. Compare row counts of markets, source observations, review cases, review history,
   audit records, import batches and the materialized view.
5. Run the same review history query in both databases and compare the results.

Writes evidence/restore_results.txt.
"""
from __future__ import annotations

import os
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

from src import db  # noqa: E402
from src.config import load_settings  # noqa: E402
from src.formatting import format_table  # noqa: E402

EVIDENCE = ROOT / "evidence"
EVIDENCE.mkdir(exist_ok=True)
BACKUPS = ROOT / "backups"
BACKUPS.mkdir(exist_ok=True)

COUNT_TABLES = ["markets", "commodities", "price_series", "source_observations",
                "import_batches", "import_rejections", "review_cases",
                "review_case_history", "review_audit"]

REVIEW_HISTORY_QUERY = """
SELECT history_id, case_id, observation_id, obs_date, market, commodity, price, action,
       actor, action_at, priority, decision, reason, current_case_status, current_decision, audit_id
FROM v_review_history
ORDER BY history_id
"""


def tool(name: str, settings) -> str:
    path = db.find_pg_tool(name, settings)
    if path is None:
        raise SystemExit(f"{name} not found. Add PostgreSQL's bin directory to PATH or set PG_BIN in .env.")
    return path


def main() -> int:
    settings = load_settings()
    source = settings.admin
    restore_name = source.dbname + "_restore"
    target = source.for_db(restore_name)
    maintenance = source.for_db("postgres")
    pg_dump = tool("pg_dump", settings)
    pg_restore = tool("pg_restore", settings)
    dump_file = BACKUPS / f"{source.dbname}.dump"

    out = ["=" * 78, "BACKUP AND RESTORE EVIDENCE", f"Run at {datetime.now(timezone.utc).isoformat(timespec='seconds')} (UTC)", "=" * 78, ""]

    with db.connection(source) as conn:
        obs = db.fetch_one(conn, "SELECT count(*) AS n FROM source_observations")["n"]
        cases = db.fetch_one(conn, "SELECT count(*) AS n FROM review_cases")["n"]
    if obs == 0 or cases == 0:
        print("The main database must be populated (import + evidence_main.py) before the backup test.")
        return 1

    env = os.environ.copy()
    env["PGPASSWORD"] = source.password

    # 0. Fresh restore target
    db.run_psql(maintenance, sql=f'DROP DATABASE IF EXISTS "{restore_name}" WITH (FORCE);', settings=settings)
    db.run_psql(maintenance, sql=f'CREATE DATABASE "{restore_name}";', settings=settings)

    # 1. Backup
    cmd_dump = [pg_dump, "-h", source.host, "-p", str(source.port), "-U", source.user, "-d", source.dbname,
                "--format=custom", "--file", str(dump_file), "--verbose"]
    dump = subprocess.run(cmd_dump, env=env, capture_output=True, text=True)
    if dump.returncode != 0:
        print(dump.stderr)
        return 1
    version = subprocess.run([pg_dump, "--version"], capture_output=True, text=True).stdout.strip()
    out.append(f"Tool: {version}")
    out.append(f"Backup command: pg_dump -h {source.host} -p {source.port} -U {source.user} -d {source.dbname} --format=custom --file {dump_file.relative_to(ROOT)}")
    out.append(f"Backup file: {dump_file.relative_to(ROOT)} ({dump_file.stat().st_size:,} bytes)")
    out.append("pg_dump verbose log (last lines):")
    out.extend("  " + line for line in dump.stderr.strip().splitlines()[-6:])
    out.append("")

    # 2-3. Restore into the second database
    cmd_restore = [pg_restore, "-h", target.host, "-p", str(target.port), "-U", target.user, "-d", target.dbname,
                   "--no-owner", "--exit-on-error", str(dump_file)]
    restore = subprocess.run(cmd_restore, env=env, capture_output=True, text=True)
    if restore.returncode != 0:
        print(restore.stderr)
        return 1
    out.append(f"Restore command: pg_restore -h {target.host} -p {target.port} -U {target.user} -d {target.dbname} --no-owner --exit-on-error {dump_file.relative_to(ROOT)}")
    out.append(f"Restore into second database '{restore_name}': exit code {restore.returncode} (success)")
    out.append("")

    # 4-5. Compare counts and the review history query
    with db.connection(source) as src_conn, db.connection(target) as dst_conn:
        count_rows = []
        all_equal = True
        for table in COUNT_TABLES:
            a = db.fetch_one(src_conn, f"SELECT count(*) AS n FROM {table}")["n"]
            b = db.fetch_one(dst_conn, f"SELECT count(*) AS n FROM {table}")["n"]
            count_rows.append({"table": table, "source_db": a, "restored_db": b, "equal": a == b})
            all_equal = all_equal and a == b
        src_mv = db.fetch_one(src_conn, "SELECT count(*) AS rows, sum(observation_count) AS obs FROM mv_monthly_price_summary")
        dst_mv = db.fetch_one(dst_conn, "SELECT count(*) AS rows, sum(observation_count) AS obs FROM mv_monthly_price_summary")
        count_rows.append({"table": "mv_monthly_price_summary (rows)", "source_db": src_mv["rows"], "restored_db": dst_mv["rows"], "equal": src_mv["rows"] == dst_mv["rows"]})
        count_rows.append({"table": "mv_monthly_price_summary (sum obs)", "source_db": src_mv["obs"], "restored_db": dst_mv["obs"], "equal": src_mv["obs"] == dst_mv["obs"]})
        all_equal = all_equal and src_mv == dst_mv

        out.append("Row counts in both databases:")
        out.append(format_table(["table", "source_db", "restored_db", "equal"], count_rows))
        out.append("")

        src_hist = db.fetch_all(src_conn, REVIEW_HISTORY_QUERY)
        dst_hist = db.fetch_all(dst_conn, REVIEW_HISTORY_QUERY)
        out.append("Same review history query (v_review_history) in both databases:")
        out.append(format_table(["history_id", "case_id", "observation_id", "obs_date", "market", "price", "action", "actor", "decision", "current_case_status", "audit_id"], dst_hist))
        out.append("")
        out.append(f"Review history rows: source={len(src_hist)}, restored={len(dst_hist)}, identical={src_hist == dst_hist}")
        out.append(f"All compared values equal: {all_equal and src_hist == dst_hist}")
        out.append("")
        out.append("The restore target database was left in place for inspection; drop it with:")
        out.append(f"  psql -d postgres -c 'DROP DATABASE IF EXISTS \"{restore_name}\" WITH (FORCE);'")

        (EVIDENCE / "restore_results.txt").write_text("\n".join(out) + "\n", encoding="utf-8")
        print("\n".join(out))
        return 0 if (all_equal and src_hist == dst_hist) else 1


if __name__ == "__main__":
    raise SystemExit(main())
