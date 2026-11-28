-- Restoring a route to an earlier version is recorded as its own change type.
ALTER TABLE route_configuration_versions DROP CONSTRAINT chk_route_version_change_type;
ALTER TABLE route_configuration_versions
    ADD CONSTRAINT chk_route_version_change_type
    CHECK (change_type IN ('CREATED', 'UPDATED', 'ACTIVATED', 'DEACTIVATED', 'DELETED', 'ROLLED_BACK'));
