SET search_path = map, public;

DO $$
BEGIN
    IF EXISTS (
        SELECT plan_id
        FROM map_versions
        WHERE plan_id IS NOT NULL
          AND status = 'DRAFT'
        GROUP BY plan_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'Cannot enforce one draft map version per plan: existing plans have multiple drafts';
    END IF;
END $$;

CREATE UNIQUE INDEX uq_map_versions_one_draft_per_plan
    ON map_versions(plan_id)
    WHERE plan_id IS NOT NULL AND status = 'DRAFT';
