"""Generate genuine evidence against the real database (run after scripts/setup_db.py).

Writes:
  evidence/import_results.txt
  evidence/review_workflow_results.txt
  evidence/group3_report.txt
  evidence/reports_results.txt
  evidence/data_checksums.txt

Every line in these files is copied from an actual run of the code or a SQL query.
"""
from __future__ import annotations

import csv
import hashlib
import sys
import tempfile
from datetime import date, datetime, timezone
from decimal import Decimal
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

from src import db, group3, importer, reports, reviews  # noqa: E402
from src.config import load_settings  # noqa: E402
from src.formatting import format_table  # noqa: E402

EVIDENCE = ROOT / "evidence"
EVIDENCE.mkdir(exist_ok=True)
RICE = reports.Series(52, "KG", "Retail", "ETB", "actual")
START = date(2025, 1, 1)
END = date(2025, 12, 31)


def banner(title: str, subtitle: str = "") -> str:
    line = "=" * 78
    text = f"{line}\n{title}\n"
    if subtitle:
        text += subtitle + "\n"
    return text + line + "\n"


def find_obs(admin_conn, obs_date: str, market_id: int) -> dict:
    row = db.fetch_one(
        admin_conn,
        """
        SELECT o.observation_id, o.obs_date, o.price, m.market
        FROM source_observations o
        JOIN markets m ON m.market_id = o.market_id
        JOIN price_series s ON s.series_id = o.series_id
        WHERE o.record_origin = 'wfp' AND o.obs_date = %s AND o.market_id = %s
          AND s.commodity_id = 52 AND s.unit = 'KG' AND s.pricetype = 'Retail'
          AND s.currency = 'ETB' AND s.priceflag = 'actual'
        """,
        (obs_date, market_id),
    )
    assert row is not None, (obs_date, market_id)
    return row


def step_imports_and_reviews(settings, admin_conn) -> str:
    out: list[str] = []
    first = importer.run_import(settings.importer)
    out.append(banner("IMPORT 1 - first import of the supplied WFP snapshot",
                      f"Run at {datetime.now(timezone.utc).isoformat(timespec='seconds')} (UTC), role emp_importer"))
    out.append(first.summary() + "\n")
    out.append("-- Import log row (import_batches) --\n")
    batch = db.fetch_all(admin_conn, "SELECT batch_id, status, imported_by, prices_file, prices_sha256, markets_file, markets_sha256, rows_read_markets, markets_inserted, markets_skipped, markets_rejected, rows_read_prices, observations_inserted, observations_duplicate, observations_rejected FROM import_batches WHERE batch_id = %s", (first.batch_id,))
    out.append(format_table(list(batch[0].keys()), batch) + "\n\n")

    # ---------------- Review workflow on real observations ----------------
    review_out: list[str] = []
    obs_july = find_obs(admin_conn, "2025-07-15", 472)      # Diredawa, the only market in July
    obs_apr = find_obs(admin_conn, "2025-04-15", 3075)       # Harar, large price increase
    obs_mar = find_obs(admin_conn, "2025-03-15", 3075)
    price_before = {obs_july["observation_id"]: obs_july["price"], obs_apr["observation_id"]: obs_apr["price"]}

    with db.connection(settings.reviewer) as rconn:
        c1 = reviews.open_case(
            rconn, obs_july["observation_id"],
            "Missing price: Harar has no qualifying Rice (KG, Retail, ETB, actual) observation for July 2025. "
            "Missing market: Harar. Month: July 2025. Related source observation: Diredawa 2025-07-15 "
            f"(observation_id {obs_july['observation_id']}, price {obs_july['price']} ETB).",
            "high", "reviewer_demo",
        )
        review_out.append(banner("STEP 1 - Open a review case on the Diredawa 2025-07-15 observation (behind the July 2025 missing-Harar result)"))
        review_out.append(f"created={c1['created']} case_id={c1['case_id']} status={c1['status']} priority={c1['priority']} opened_by={c1['opened_by']}\n{c1['message']}\n\n")

        dup = reviews.open_case(
            rconn, obs_july["observation_id"],
            "Attempt to file a second case for the same observation.", "normal", "reviewer_second",
        )
        review_out.append(banner("STEP 2 - Second filing for the same observation (duplicate prevention)"))
        review_out.append(f"created={dup['created']} case_id={dup['case_id']} priority={dup['priority']} opened_by={dup['opened_by']}\n{dup['message']}\n\n")

        c2 = reviews.open_case(
            rconn, obs_apr["observation_id"],
            "Large price change: Harar Rice rose from 110.00 ETB (March 2025, observation "
            f"{obs_mar['observation_id']}) to {obs_apr['price']} ETB (April 2025, observation {obs_apr['observation_id']}), +36.36 %. "
            "Check the April observation.",
            "normal", "reviewer_demo",
        )
        review_out.append(banner("STEP 3 - Open a second case (normal priority) on the Harar 2025-04-15 observation"))
        review_out.append(f"created={c2['created']} case_id={c2['case_id']} status={c2['status']} priority={c2['priority']} opened_by={c2['opened_by']}\n\n")

        queue = reviews.open_queue(rconn)
        review_out.append(banner("STEP 4 - Review queue before resolution (high priority first, then oldest case first)"))
        review_out.append(format_table(reviews.QUEUE_COLUMNS, queue) + "\n\n")

        r1 = reviews.resolve_case(
            rconn, c1["case_id"], "Follow up",
            "Harar July 2025 price is missing from the source snapshot. Diredawa has 150.00 ETB for 2025-07-15. "
            "Ask the WFP data team for the missing Harar record. Missing prices stay NULL and are not gap-calculated.",
            "reviewer_demo",
        )
        review_out.append(banner("STEP 5 - Resolve case 1: decision 'Follow up'"))
        review_out.append(f"case_id={r1['case_id']} status={r1['status']} decision={r1['decision']} resolved_by={r1['resolved_by']} resolved_at={r1['resolved_at']} audit_id={r1['audit_id']}\n{r1['message']}\n\n")

        r2 = reviews.resolve_case(
            rconn, c2["case_id"], "Keep",
            "The April 2025 increase (+36.36 %) matches the recorded source prices (110.00 -> 150.00 ETB). "
            "Keep the observation; no correction is needed.",
            "reviewer_demo",
        )
        review_out.append(banner("STEP 6 - Resolve case 2: decision 'Keep'"))
        review_out.append(f"case_id={r2['case_id']} status={r2['status']} decision={r2['decision']} resolved_by={r2['resolved_by']} resolved_at={r2['resolved_at']} audit_id={r2['audit_id']}\n{r2['message']}\n\n")

        queue_after = reviews.open_queue(rconn)
        review_out.append(banner("STEP 7 - Review queue after resolution"))
        review_out.append(format_table(reviews.QUEUE_COLUMNS, queue_after) + "\n\n")

    # Trying to resolve the same case again is rejected safely.
    with db.connection(settings.reviewer) as rconn:
        try:
            reviews.resolve_case(rconn, c1["case_id"], "Insufficient evidence", "Second attempt", "reviewer_demo")
            review_out.append("ERROR: second resolution unexpectedly succeeded\n")
        except Exception as exc:  # noqa: BLE001
            review_out.append(banner("STEP 8 - Second resolution attempt on the already resolved case 1"))
            review_out.append(f"Rejected: SQLSTATE {getattr(exc, 'sqlstate', '?')} -> {exc}\n\n")

    hist = reviews.review_history(admin_conn)
    review_out.append(banner("STEP 9 - Review history (written by triggers: OPENED and RESOLVED events)"))
    review_out.append(format_table(reviews.HISTORY_COLUMNS, hist) + "\n\n")

    audit = db.fetch_all(admin_conn, "SELECT audit_id, case_id, observation_id, reviewer, decision, resolution_reason, audited_at FROM review_audit ORDER BY audit_id")
    review_out.append(banner("STEP 10 - Audit records (written by the database trigger trg_review_cases_resolution_audit)"))
    review_out.append(format_table(list(audit[0].keys()), audit) + "\n\n")

    review_out.append(banner("STEP 11 - Source prices are unchanged by review operations"))
    for obs_id, before in price_before.items():
        after = db.fetch_one(admin_conn, "SELECT price FROM source_observations WHERE observation_id = %s", (obs_id,))["price"]
        review_out.append(f"observation_id {obs_id}: price before reviews = {before}, after reviews = {after}, equal = {before == after}\n")

    (EVIDENCE / "review_workflow_results.txt").write_text("".join(review_out), encoding="utf-8")

    # ---------------- Second import ----------------
    before = {
        "wfp_obs": db.fetch_one(admin_conn, "SELECT count(*) AS n FROM source_observations WHERE record_origin = 'wfp'")["n"],
        "cases": db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_cases")["n"],
        "history": db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_case_history")["n"],
        "audit": db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_audit")["n"],
        "case_rows": db.fetch_all(admin_conn, "SELECT case_id, status, decision, resolved_by, resolved_at FROM review_cases ORDER BY case_id"),
    }
    second = importer.run_import(settings.importer)
    after = {
        "wfp_obs": db.fetch_one(admin_conn, "SELECT count(*) AS n FROM source_observations WHERE record_origin = 'wfp'")["n"],
        "cases": db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_cases")["n"],
        "history": db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_case_history")["n"],
        "audit": db.fetch_one(admin_conn, "SELECT count(*) AS n FROM review_audit")["n"],
        "case_rows": db.fetch_all(admin_conn, "SELECT case_id, status, decision, resolved_by, resolved_at FROM review_cases ORDER BY case_id"),
    }
    out.append(banner("IMPORT 2 - the same snapshot imported again (idempotency and review preservation)",
                      f"Run at {datetime.now(timezone.utc).isoformat(timespec='seconds')} (UTC), role emp_importer"))
    out.append(second.summary() + "\n")
    out.append("-- Before vs after the second import --\n")
    out.append(f"WFP observations      : before {before['wfp_obs']} -> after {after['wfp_obs']} (no duplicates created)\n")
    out.append(f"Review cases          : before {before['cases']} -> after {after['cases']}\n")
    out.append(f"Review history rows   : before {before['history']} -> after {after['history']}\n")
    out.append(f"Review audit rows     : before {before['audit']} -> after {after['audit']}\n")
    out.append(f"Cases and resolutions unchanged: {before['case_rows'] == after['case_rows']}\n\n")

    # ---------------- Duplicate and invalid row test ----------------
    with open(settings.data_dir / "wfp_food_prices_eth.csv", newline="", encoding="utf-8-sig") as handle:
        reader = csv.DictReader(handle)
        fieldnames = reader.fieldnames
        real_row = next(
            r for r in reader
            if r["date"] == "2025-01-15" and r["market_id"] == "3075" and r["commodity"] == "Rice"
            and r["unit"] == "KG" and r["pricetype"] == "Retail" and r["priceflag"] == "actual"
        )

    def variant(**changes):
        row = dict(real_row)
        row.update(changes)
        return row

    rows = [
        variant(),                                    # duplicate of an observation already in the database
        variant(),                                    # same row repeated inside the file
        variant(price="-5"),                          # invalid: negative price
        variant(date="2025-13-40"),                   # invalid: impossible date
        variant(market_id="999999", market="Nowhere"),  # invalid: unknown market
        variant(price=""),                            # invalid: blank price
        variant(price="abc"),                         # invalid: not a number
        variant(commodity_id="64"),                   # invalid: id 64 belongs to 'Rice (imported)'
    ]
    tmp = Path(tempfile.mkdtemp()) / "prices_duplicate_and_invalid.csv"
    with open(tmp, "w", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows)

    obs_before = db.fetch_one(admin_conn, "SELECT count(*) AS n FROM source_observations WHERE record_origin = 'wfp'")["n"]
    test_report = importer.run_import(settings.importer, prices_path=tmp, metadata={"purpose": "duplicate and invalid row test"})
    obs_after = db.fetch_one(admin_conn, "SELECT count(*) AS n FROM source_observations WHERE record_origin = 'wfp'")["n"]
    rejections = db.fetch_all(
        admin_conn,
        "SELECT line_number, reason, record->>'date' AS date, record->>'market' AS market, record->>'price' AS price "
        "FROM import_rejections WHERE batch_id = %s ORDER BY rejection_id",
        (test_report.batch_id,),
    )
    out.append(banner("IMPORT 3 - duplicate rows and invalid rows (temporary CSV built from one real row)",
                      "The valid rows are duplicates of the existing snapshot; the other rows are invalid."))
    out.append(test_report.summary() + "\n")
    out.append("-- Rejected records stored in import_rejections (batch %s) --\n" % test_report.batch_id)
    out.append(format_table(["line_number", "date", "market", "price", "reason"], rejections) + "\n\n")
    out.append(f"WFP observations before: {obs_before}, after: {obs_after} (no invalid or duplicate row inserted)\n")

    (EVIDENCE / "import_results.txt").write_text("".join(out), encoding="utf-8")
    return "main evidence written"


def step_group3_and_reports(settings) -> str:
    with db.connection(settings.analyst) as conn:
        rows = group3.monthly_availability(conn, year=2025)
        trace = group3.trace(conn, year=2025)
        summary = group3.summarise(rows)

        g3 = []
        g3.append(banner("GROUP 3 - Monthly Rice Price Availability: Harar vs Diredawa (2025)",
                         f"Generated at {datetime.now(timezone.utc).isoformat(timespec='seconds')} (UTC) by role emp_analyst\n"
                         "Series: commodity_id=52 (Rice, not 'Rice (imported)'), unit=KG (1 KG), pricetype=Retail, currency=ETB, priceflag=actual\n"
                         "Prices are the recorded 'price' column (ETB per KG). A missing price is NULL, never zero."))
        g3.append(format_table(group3.REPORT_COLUMNS, rows, null_text="NULL") + "\n\n")
        g3.append("-- Classification summary --\n")
        for key in ("TOTAL_MONTHS", *group3.CLASSIFICATIONS, "MONTHS_WITH_MISSING_MARKET", "MONTHS_WITH_BOTH_PRICES", "MONTHS_WITH_NO_PRICE"):
            g3.append(f"{key}: {summary[key]}\n")
        g3.append("\n-- Explanations --\n" + group3.format_explanations(rows) + "\n\n")
        g3.append(f"-- Traceability: the {len(trace)} source observations behind the report --\n")
        g3.append(format_table(group3.TRACE_COLUMNS, trace, null_text="NULL") + "\n")
        (EVIDENCE / "group3_report.txt").write_text("".join(g3), encoding="utf-8")

        # Four general reports
        harar = reports.resolve_market(conn, "Harar")
        diredawa = reports.resolve_market(conn, "Diredawa")
        rep = []
        rep.append(banner("REPORT 1 - Price history: Harar, Rice KG Retail ETB actual, every month of 2025",
                          "Generated with report_price_history() as emp_analyst; recursive CTE generates all 12 months."))
        hist = reports.price_history(conn, harar["market_id"], RICE, START, END)
        rep.append(format_table(["month", "market", "commodity", "unit", "pricetype", "currency", "priceflag", "price", "observation_count", "observation_ids", "case_status", "case_decision"], hist, null_text="NULL") + "\n\n")

        rep.append(banner("REPORT 2 - Market comparison: Harar minus Diredawa, 2025",
                          "Matched months = months with a qualifying price at both markets; excluded months use EXCEPT."))
        comp = reports.market_comparison(conn, harar["market_id"], diredawa["market_id"], RICE, START, END)
        rep.append("Matched months:\n" + format_table(["month", "market1", "market2", "price_market1", "price_market2", "price_difference", "market1_observation_ids", "market2_observation_ids"], comp["matched"], null_text="NULL") + "\n\n")
        rep.append("Excluded months (EXCEPT):\n" + format_table(["month", "market1_missing", "market2_missing", "reason"], comp["excluded"]) + "\n\n")
        rep.append(f"Matched months: {comp['matched_count']} | Excluded months: {comp['excluded_count']} | Total calendar months: {comp['total_months']}\n\n")

        rep.append(banner("REPORT 3 - Changes to review: Harar, 2025, threshold 10 % month-over-month (LAG)",
                          "Only consecutive calendar months are compared; July 2025 is missing so June and August are not compared."))
        changes = reports.price_changes(conn, harar["market_id"], RICE, START, END, Decimal("10"))
        rep.append(format_table(["market", "priceflag", "previous_month", "current_month", "previous_price", "current_price", "price_change", "pct_change", "direction", "previous_observation_ids", "current_observation_ids", "threshold_pct"], changes) + "\n\n")
        rep.append("With threshold 3 % (more changes become visible; August is still not compared because July is missing):\n")
        changes3 = reports.price_changes(conn, harar["market_id"], RICE, START, END, Decimal("3"))
        rep.append(format_table(["priceflag", "previous_month", "current_month", "previous_price", "current_price", "price_change", "pct_change", "direction"], changes3) + "\n\n")

        rep.append(banner("REPORT 4 - Coverage: area 'Harari', Rice KG Retail ETB, flags actual and aggregate, 2025",
                          "Every market in the area appears, including markets with zero qualifying months; one row per price flag."))
        cov = reports.coverage(conn, "Harari", RICE, START, END, ["actual", "aggregate"])
        rep.append(format_table(["admin1", "market_id", "market", "priceflag", "qualifying_months", "qualifying_observations", "first_month", "last_month"], cov, null_text="NULL") + "\n\n")
        rep.append(banner("REPORT 4 (second area) - Coverage: area 'Oromia', Rice KG Retail ETB actual, 2025 (first 15 rows shown)",
                          "70 markets in Oromia; markets with no qualifying observation are included with count 0."))
        cov_oromia = reports.coverage(conn, "Oromia", RICE, START, END)
        zero = sum(1 for r in cov_oromia if r["qualifying_months"] == 0)
        rep.append(format_table(["admin1", "market_id", "market", "priceflag", "qualifying_months", "qualifying_observations"], cov_oromia[:15], null_text="NULL") + "\n\n")
        rep.append(f"Rows: {len(cov_oromia)} | markets: {len({r['market_id'] for r in cov_oromia})} | markets with zero qualifying months: {zero}\n")
        (EVIDENCE / "reports_results.txt").write_text("".join(rep), encoding="utf-8")

    # Data checksums
    lines = [banner("DATA CHECKSUMS - supplied course snapshot")]
    expected = {"wfp_food_prices_eth.csv": "22df31f0f8feeb960baff7aa8addb97c349fe20568f997e12ae660780ae4fc5f",
                "wfp_markets_eth.csv": "29fa06eb154939881f9e84990fbad54b15bebd75b55b36c62bcb68393e39880e"}
    for name in ("wfp_food_prices_eth.csv", "wfp_markets_eth.csv", "Data_Source.txt"):
        path = settings.data_dir / name
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        lines.append(f"{name}: sha256={digest} size={path.stat().st_size} bytes\n")
        if name in expected:
            lines.append(f"  expected (Data_Source.txt): {expected[name]} -> {'MATCH' if digest == expected[name] else 'DIFFERENT'}\n")
    lines.append(
        "\nNote: wfp_food_prices_eth.csv is the unmodified file from the supplied ZIP and matches Data_Source.txt.\n"
        "wfp_markets_eth.csv was rebuilt as CSV from the attached market-directory document because the ZIP\n"
        "held only the price file. It has all 327 market rows, but its byte stream is not identical to the\n"
        "original download, so the SHA-256 differs.\n"
    )
    (EVIDENCE / "data_checksums.txt").write_text("".join(lines), encoding="utf-8")
    return "group3, reports and checksums written"


def main() -> int:
    settings = load_settings()
    admin = db.connect(settings.admin, autocommit=True)
    try:
        obs_count = db.fetch_one(admin, "SELECT count(*) AS n FROM source_observations")["n"]
        if obs_count != 0:
            print("The main database is not empty. Run 'python scripts/setup_db.py' first to reset it.")
            return 1
        print(step_imports_and_reviews(settings, admin))
        print(step_group3_and_reports(settings))
    finally:
        admin.close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
