SET search_path = map, public;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM imported_plans
        GROUP BY map_version_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'Cannot migrate imported plans: a map version is associated with multiple plans';
    END IF;
END $$;

ALTER TABLE imported_plans RENAME TO plans;

ALTER TABLE map_versions
    ADD COLUMN plan_id UUID;

UPDATE map_versions AS map_version
SET plan_id = plan.id
FROM plans AS plan
WHERE plan.map_version_id = map_version.id;

ALTER TABLE map_versions
    ADD CONSTRAINT fk_map_version_plan
        FOREIGN KEY (plan_id)
        REFERENCES plans(id)
        ON DELETE SET NULL;

CREATE INDEX idx_map_versions_plan_id ON map_versions(plan_id);

DROP INDEX IF EXISTS idx_imported_plan_map_version_id;

ALTER TABLE plans
    DROP CONSTRAINT fk_imported_plan_map_version,
    DROP COLUMN map_version_id;
