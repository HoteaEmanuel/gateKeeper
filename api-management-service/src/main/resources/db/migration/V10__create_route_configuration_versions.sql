-- One row per change to a route: a full snapshot of its configuration, serialised as JSON text.
-- route_id deliberately has no foreign key: routes are hard-deleted, and the DELETED row
-- (and the rest of the history) must outlive the route it describes.
CREATE TABLE route_configuration_versions (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organisation_id         BIGINT       NOT NULL REFERENCES organisations (id),
    route_id                BIGINT       NOT NULL,
    version_number          BIGINT       NOT NULL,
    change_type             VARCHAR(20)  NOT NULL,
    configuration_snapshot  TEXT         NOT NULL,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_route_version_change_type CHECK (change_type IN ('CREATED', 'UPDATED', 'DELETED')),
    CONSTRAINT uq_route_version UNIQUE (route_id, version_number)
);

CREATE INDEX idx_route_versions_organisation ON route_configuration_versions (organisation_id);
