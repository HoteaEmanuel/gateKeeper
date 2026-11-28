-- Audit trail of actions performed through the management (control plane) API.
-- organisation_id is NULL for platform-level actions.
CREATE TABLE control_plane_audit_records (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organisation_id  BIGINT       REFERENCES organisation (id),
    actor            VARCHAR(255) NOT NULL,
    action           VARCHAR(100) NOT NULL,
    resource_type    VARCHAR(100) NOT NULL,
    resource_id      VARCHAR(255),
    correlation_id   VARCHAR(100),
    duration_ms      BIGINT,
    result           VARCHAR(50)  NOT NULL,
    details          TEXT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_organisation_created ON control_plane_audit_records (organisation_id, created_at DESC);
CREATE INDEX idx_audit_correlation          ON control_plane_audit_records (correlation_id);
