-- ============================================================================
-- Audit triggers and immutability guards for the review workflow.
--
--   * Opening a case writes an OPENED row to review_case_history.
--   * Resolving a case (OPEN -> RESOLVED) writes BOTH the RESOLVED history row
--     and the review_audit row in the same transaction, whatever client runs
--     the UPDATE (the Python application, psql, or any other SQL tool).
--   * Resolved cases, review history and audit records can never be changed
--     or deleted. Review cases can never be deleted.
-- ============================================================================

-- 1. History row when a case is opened.
CREATE OR REPLACE FUNCTION fn_review_case_opened_history()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO review_case_history (case_id, action, actor, action_at, priority, reason, details)
    VALUES (NEW.case_id, 'OPENED', NEW.opened_by, NEW.opened_at, NEW.priority, NEW.reason,
            'Review case opened');
    RETURN NULL;
END;
$$;

-- 2. Guard: an open case can only move to RESOLVED, and a resolved case is immutable.
CREATE OR REPLACE FUNCTION fn_review_case_guard_update()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.status = 'RESOLVED' THEN
        RAISE EXCEPTION 'Review case % is already resolved and cannot be changed', OLD.case_id
            USING ERRCODE = '55000';
    END IF;
    -- OLD.status = 'OPEN' here. The only allowed update is the resolution itself,
    -- which must set status = 'RESOLVED' with the resolution fields (table CHECK).
    IF NEW.status <> 'RESOLVED' THEN
        RAISE EXCEPTION 'Open review case % can only be resolved, not edited', OLD.case_id
            USING ERRCODE = '55000';
    END IF;
    RETURN NEW;
END;
$$;

-- 3. Audit + history when a case is resolved. Runs AFTER the row update, in the
--    same transaction. If either insert fails, the resolution is rolled back.
CREATE OR REPLACE FUNCTION fn_review_case_resolution_audit()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO review_audit (case_id, observation_id, reviewer, decision, resolution_reason, audited_at)
    VALUES (NEW.case_id, NEW.observation_id, NEW.resolved_by, NEW.decision,
            NEW.resolution_reason, NEW.resolved_at);

    INSERT INTO review_case_history (case_id, action, actor, action_at, priority, reason, decision, details)
    VALUES (NEW.case_id, 'RESOLVED', NEW.resolved_by, NEW.resolved_at, NEW.priority,
            NEW.resolution_reason, NEW.decision, 'Resolution recorded');
    RETURN NULL;
END;
$$;

-- 4. Review cases are never deleted (they are preserved forever).
CREATE OR REPLACE FUNCTION fn_review_case_no_delete()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Review cases are kept permanently and cannot be deleted (case_id %)', OLD.case_id
        USING ERRCODE = '55000';
END;
$$;

-- 5. History and audit tables are append-only.
CREATE OR REPLACE FUNCTION fn_review_append_only()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION '% is append-only: % is not allowed', TG_TABLE_NAME, TG_OP
        USING ERRCODE = '55000';
END;
$$;

-- Triggers
DROP TRIGGER IF EXISTS trg_review_cases_opened_history ON review_cases;
CREATE TRIGGER trg_review_cases_opened_history
    AFTER INSERT ON review_cases
    FOR EACH ROW
    EXECUTE FUNCTION fn_review_case_opened_history();

DROP TRIGGER IF EXISTS trg_review_cases_guard_update ON review_cases;
CREATE TRIGGER trg_review_cases_guard_update
    BEFORE UPDATE ON review_cases
    FOR EACH ROW
    EXECUTE FUNCTION fn_review_case_guard_update();

DROP TRIGGER IF EXISTS trg_review_cases_resolution_audit ON review_cases;
CREATE TRIGGER trg_review_cases_resolution_audit
    AFTER UPDATE OF status ON review_cases
    FOR EACH ROW
    EXECUTE FUNCTION fn_review_case_resolution_audit();

DROP TRIGGER IF EXISTS trg_review_cases_no_delete ON review_cases;
CREATE TRIGGER trg_review_cases_no_delete
    BEFORE DELETE ON review_cases
    FOR EACH ROW
    EXECUTE FUNCTION fn_review_case_no_delete();

DROP TRIGGER IF EXISTS trg_review_case_history_append_only ON review_case_history;
CREATE TRIGGER trg_review_case_history_append_only
    BEFORE UPDATE OR DELETE ON review_case_history
    FOR EACH ROW
    EXECUTE FUNCTION fn_review_append_only();

DROP TRIGGER IF EXISTS trg_review_audit_append_only ON review_audit;
CREATE TRIGGER trg_review_audit_append_only
    BEFORE UPDATE OR DELETE ON review_audit
    FOR EACH ROW
    EXECUTE FUNCTION fn_review_append_only();
