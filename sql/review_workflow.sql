-- ============================================================================
-- Review workflow functions.
--
-- Both functions are SECURITY DEFINER so the reviewer role does not need direct
-- INSERT / UPDATE rights on review tables. Reviewers can only file and resolve
-- cases through these functions. Review operations never touch source_observations.
-- ============================================================================

-- ---------------------------------------------------------------------------
-- open_review_case: file a review case on one source observation.
-- If an OPEN case already exists for that observation, the existing case is
-- returned with created = FALSE instead of creating a duplicate.
-- Concurrency: the partial unique index uq_one_open_case_per_observation makes
-- the INSERT ... ON CONFLICT DO NOTHING atomic. A concurrent second filing
-- waits for the first transaction; if the first commits, the second conflicts
-- and reads the committed open case.
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION open_review_case(
    p_observation_id BIGINT,
    p_reason         TEXT,
    p_priority       TEXT,
    p_opened_by      TEXT
)
RETURNS TABLE (
    case_id        BIGINT,
    created        BOOLEAN,
    observation_id BIGINT,
    status         TEXT,
    priority       TEXT,
    opened_by      TEXT,
    opened_at      TIMESTAMPTZ,
    message        TEXT
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
#variable_conflict use_column
DECLARE
    v_case_id BIGINT;
    v_created BOOLEAN := FALSE;
BEGIN
    IF p_priority IS NULL OR p_priority NOT IN ('high', 'normal') THEN
        RAISE EXCEPTION 'Invalid priority "%": use high or normal', p_priority
            USING ERRCODE = '22023';
    END IF;
    IF p_reason IS NULL OR btrim(p_reason) = '' THEN
        RAISE EXCEPTION 'A reason is required to open a review case'
            USING ERRCODE = '22023';
    END IF;
    IF p_opened_by IS NULL OR btrim(p_opened_by) = '' THEN
        RAISE EXCEPTION 'The reviewer name (opened_by) is required'
            USING ERRCODE = '22023';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM source_observations so WHERE so.observation_id = p_observation_id) THEN
        RAISE EXCEPTION 'Source observation % does not exist', p_observation_id
            USING ERRCODE = '23503';
    END IF;

    INSERT INTO review_cases (observation_id, opened_by, reason, priority)
    VALUES (p_observation_id, btrim(p_opened_by), btrim(p_reason), p_priority)
    ON CONFLICT (observation_id) WHERE status = 'OPEN' DO NOTHING
    RETURNING review_cases.case_id INTO v_case_id;

    IF v_case_id IS NOT NULL THEN
        v_created := TRUE;
    ELSE
        SELECT rc.case_id INTO v_case_id
        FROM review_cases rc
        WHERE rc.observation_id = p_observation_id
          AND rc.status = 'OPEN';
    END IF;

    RETURN QUERY
    SELECT rc.case_id,
           v_created,
           rc.observation_id,
           rc.status,
           rc.priority,
           rc.opened_by,
           rc.opened_at,
           CASE WHEN v_created
                THEN 'Review case created.'
                ELSE 'An open review case already exists for this observation; the existing case is returned.'
           END
    FROM review_cases rc
    WHERE rc.case_id = v_case_id;
END;
$$;

-- ---------------------------------------------------------------------------
-- resolve_review_case: resolve an OPEN case with exactly one decision.
-- Locking: SELECT ... FOR UPDATE locks the case row. Transaction isolation is
-- READ COMMITTED. A concurrent resolver waits on the row lock; after the first
-- transaction commits, the second sees status = RESOLVED and is rejected
-- safely (SQLSTATE 55000). The audit record is written by the trigger
-- trg_review_cases_resolution_audit in the same transaction.
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION resolve_review_case(
    p_case_id           BIGINT,
    p_decision          TEXT,
    p_resolution_reason TEXT,
    p_reviewer          TEXT
)
RETURNS TABLE (
    case_id       BIGINT,
    observation_id BIGINT,
    status        TEXT,
    decision      TEXT,
    resolved_by   TEXT,
    resolved_at   TIMESTAMPTZ,
    audit_id      BIGINT,
    message       TEXT
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
#variable_conflict use_column
DECLARE
    v_case     review_cases%ROWTYPE;
    v_audit_id BIGINT;
BEGIN
    IF p_decision IS NULL OR p_decision NOT IN ('Keep', 'Follow up', 'Insufficient evidence') THEN
        RAISE EXCEPTION 'Invalid decision "%": use Keep, Follow up or Insufficient evidence', p_decision
            USING ERRCODE = '22023';
    END IF;
    IF p_resolution_reason IS NULL OR btrim(p_resolution_reason) = '' THEN
        RAISE EXCEPTION 'A resolution reason is required'
            USING ERRCODE = '22023';
    END IF;
    IF p_reviewer IS NULL OR btrim(p_reviewer) = '' THEN
        RAISE EXCEPTION 'The reviewer name is required'
            USING ERRCODE = '22023';
    END IF;

    SELECT * INTO v_case
    FROM review_cases rc
    WHERE rc.case_id = p_case_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Review case % does not exist', p_case_id
            USING ERRCODE = 'P0002';
    END IF;

    IF v_case.status <> 'OPEN' THEN
        RAISE EXCEPTION 'Review case % is already resolved (decision: %, resolved by % at %)',
            v_case.case_id, v_case.decision, v_case.resolved_by, v_case.resolved_at
            USING ERRCODE = '55000';
    END IF;

    UPDATE review_cases rc
    SET status            = 'RESOLVED',
        decision          = p_decision,
        resolution_reason = btrim(p_resolution_reason),
        resolved_by       = btrim(p_reviewer),
        resolved_at       = now()
    WHERE rc.case_id = v_case.case_id;

    -- Written by the trigger in the same transaction.
    SELECT ra.audit_id INTO v_audit_id
    FROM review_audit ra
    WHERE ra.case_id = v_case.case_id;

    RETURN QUERY
    SELECT rc.case_id, rc.observation_id, rc.status, rc.decision, rc.resolved_by, rc.resolved_at,
           v_audit_id, 'Review case resolved and audited.'
    FROM review_cases rc
    WHERE rc.case_id = v_case.case_id;
END;
$$;

COMMENT ON FUNCTION open_review_case(BIGINT, TEXT, TEXT, TEXT) IS
    'Open a review case on a source observation; returns the existing OPEN case instead of a duplicate.';
COMMENT ON FUNCTION resolve_review_case(BIGINT, TEXT, TEXT, TEXT) IS
    'Resolve one OPEN review case with Keep, Follow up or Insufficient evidence. Locks the case row; audit is written by trigger.';
