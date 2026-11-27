-- API management schema for gate_keeper

CREATE TYPE organisation_status AS ENUM ('ACTIVE', 'SUSPENDED', 'DISABLED');

CREATE TABLE organisation (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(255)        NOT NULL,
    slug        VARCHAR(100)        NOT NULL UNIQUE,
    status      organisation_status NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMPTZ         NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ         NOT NULL DEFAULT now(),
    deleted_at  TIMESTAMPTZ
);

CREATE TABLE roles (
    id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name  VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE management_users (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organisation_id  BIGINT       NOT NULL REFERENCES organisation (id),
    role_id          BIGINT       NOT NULL REFERENCES roles (id),
    username         VARCHAR(100) NOT NULL UNIQUE,
    password_hash    VARCHAR(255) NOT NULL,
    enabled          BOOLEAN      NOT NULL DEFAULT true
);

CREATE TABLE api_routes (
    route_id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    organisation_id     BIGINT       NOT NULL REFERENCES organisation (id),
    name                VARCHAR(255) NOT NULL,
    path_pattern        VARCHAR(500) NOT NULL,
    target_base_url     VARCHAR(500) NOT NULL,
    path_prefix         VARCHAR(255),
    timeout             INTEGER      NOT NULL DEFAULT 30000,  -- milliseconds
    request_per_min     INTEGER,
    idempotent          BOOLEAN      NOT NULL DEFAULT false,
    active              BOOLEAN      NOT NULL DEFAULT true,
    version_id          BIGINT
);

CREATE TABLE route_allowed_methods (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    route_id  BIGINT      NOT NULL REFERENCES api_routes (route_id) ON DELETE CASCADE,
    method    VARCHAR(10) NOT NULL,
    UNIQUE (route_id, method)
);

CREATE TABLE route_header_rules (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    route_id      BIGINT       NOT NULL REFERENCES api_routes (route_id) ON DELETE CASCADE,
    header_name   VARCHAR(255) NOT NULL,
    header_value  TEXT         NOT NULL
);

CREATE INDEX idx_management_users_organisation ON management_users (organisation_id);
CREATE INDEX idx_api_routes_organisation       ON api_routes (organisation_id);
