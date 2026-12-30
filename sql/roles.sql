-- ============================================================================
-- Database access control: least-privilege roles.
--
-- Run with psql variables (passwords come from the environment, never from git):
--   psql -d ethiopian_market_price -v ON_ERROR_STOP=1 \
--        -v importer_password="$PG_IMPORTER_PASSWORD" \
--        -v analyst_password="$PG_ANALYST_PASSWORD" \
--        -v reviewer_password="$PG_REVIEWER_PASSWORD" \
--        -f sql/roles.sql
--
--   emp_importer : loads source data (INSERT + SELECT), writes import logs,
--                  refreshes the materialized view through a function.
--   emp_analyst  : read-only. Runs reports, reads source observations and
--                  review case status. Cannot file, resolve or change anything.
--   emp_reviewer : reads the review queue and files/resolves cases ONLY through
--                  the SECURITY DEFINER functions. Cannot change source
--                  observations, review tables directly, or audit records.
-- ============================================================================

\set ON_ERROR_STOP on

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'emp_importer') THEN
        CREATE ROLE emp_importer LOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'emp_analyst') THEN
        CREATE ROLE emp_analyst LOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'emp_reviewer') THEN
        CREATE ROLE emp_reviewer LOGIN;
    END IF;
END
$$;

ALTER ROLE emp_importer WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS PASSWORD :'importer_password';
ALTER ROLE emp_analyst  WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS PASSWORD :'analyst_password';
ALTER ROLE emp_reviewer WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS PASSWORD :'reviewer_password';

-- Remove default PUBLIC access, then grant only what each role needs.
REVOKE ALL ON SCHEMA public FROM PUBLIC;
REVOKE ALL ON ALL TABLES IN SCHEMA public FROM PUBLIC;
REVOKE ALL ON ALL SEQUENCES IN SCHEMA public FROM PUBLIC;
REVOKE ALL ON ALL FUNCTIONS IN SCHEMA public FROM PUBLIC;

GRANT USAGE ON SCHEMA public TO emp_importer, emp_analyst, emp_reviewer;

-- ---------------------------------------------------------------------------
-- IMPORTER: insert source data and import logs. No review access, no UPDATE
-- or DELETE on source observations.
-- ---------------------------------------------------------------------------
GRANT SELECT, INSERT, UPDATE ON import_batches  TO emp_importer;
GRANT SELECT, INSERT         ON import_rejections TO emp_importer;
GRANT SELECT, INSERT         ON markets         TO emp_importer;
GRANT SELECT, INSERT         ON commodities     TO emp_importer;
GRANT SELECT, INSERT         ON price_flags     TO emp_importer;
GRANT SELECT, INSERT         ON price_series    TO emp_importer;
GRANT SELECT, INSERT         ON source_observations TO emp_importer;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO emp_importer;
GRANT EXECUTE ON FUNCTION refresh_monthly_summary() TO emp_importer;

-- ---------------------------------------------------------------------------
-- ANALYST: read-only access to all tables and views (reports, source
-- observations, case status, audit). Execute on the report functions only.
-- ---------------------------------------------------------------------------
GRANT SELECT ON ALL TABLES IN SCHEMA public TO emp_analyst;

GRANT EXECUTE ON FUNCTION report_price_history(INTEGER, INTEGER, TEXT, TEXT, TEXT, TEXT, DATE, DATE) TO emp_analyst;
GRANT EXECUTE ON FUNCTION report_market_comparison(INTEGER, INTEGER, INTEGER, TEXT, TEXT, TEXT, TEXT, DATE, DATE) TO emp_analyst;
GRANT EXECUTE ON FUNCTION report_market_comparison_excluded(INTEGER, INTEGER, INTEGER, TEXT, TEXT, TEXT, TEXT, DATE, DATE) TO emp_analyst;
GRANT EXECUTE ON FUNCTION report_price_changes(INTEGER, INTEGER, TEXT, TEXT, TEXT, TEXT[], DATE, DATE, NUMERIC) TO emp_analyst;
GRANT EXECUTE ON FUNCTION report_coverage(TEXT, INTEGER, TEXT, TEXT, TEXT, TEXT[], DATE, DATE) TO emp_analyst;
GRANT EXECUTE ON FUNCTION report_group3_monthly(INTEGER, INTEGER, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT) TO emp_analyst;
GRANT EXECUTE ON FUNCTION report_group3_trace(INTEGER, INTEGER, TEXT, TEXT, TEXT, TEXT, TEXT, TEXT) TO emp_analyst;

-- ---------------------------------------------------------------------------
-- REVIEWER: read the queue and file/resolve cases through two functions.
-- No INSERT/UPDATE/DELETE privileges on any table.
-- ---------------------------------------------------------------------------
GRANT SELECT ON
    markets, commodities, price_flags, price_series, source_observations,
    v_price_observations, v_open_review_queue, v_review_history,
    v_latest_case_per_observation, review_cases, review_case_history,
    review_audit, mv_monthly_price_summary
TO emp_reviewer;

GRANT EXECUTE ON FUNCTION open_review_case(BIGINT, TEXT, TEXT, TEXT) TO emp_reviewer;
GRANT EXECUTE ON FUNCTION resolve_review_case(BIGINT, TEXT, TEXT, TEXT) TO emp_reviewer;
