SET search_path = map, public;

ALTER TABLE map_versions
    DROP CONSTRAINT map_versions_status_check;

ALTER TABLE map_versions
    ADD CONSTRAINT map_versions_status_check
        CHECK (status IN ('DRAFT', 'PUBLISHED', 'UNUSED'));
