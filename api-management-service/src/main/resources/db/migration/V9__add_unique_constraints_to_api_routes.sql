-- A route name is unique within an organisation, ignoring case.
CREATE UNIQUE INDEX uq_api_routes_org_name
    ON api_routes (organisation_id, lower(name));

-- Two routes in one organisation cannot claim the same path pattern.
ALTER TABLE api_routes
    ADD CONSTRAINT uq_api_routes_org_path_pattern UNIQUE (organisation_id, path_pattern);
