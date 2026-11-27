-- Platform-level accounts are not tied to any organisation,
-- and management_users needs audit timestamps.
ALTER TABLE management_users ALTER COLUMN organisation_id DROP NOT NULL;
ALTER TABLE management_users
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now();

INSERT INTO management_users (
    organisation_id, role_id, username, password_hash, enabled, created_at, updated_at
)
SELECT NULL, roles.id, 'platform-admin',
       '$2y$10$v.BZoOIJKN7p7npEjbdYK.60FZwHzhsWJipdfbIJvfFJl0LUuLXWC',
       TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM roles WHERE roles.name = 'PLATFORM_ADMIN';

INSERT INTO management_users (
    organisation_id, role_id, username, password_hash, enabled, created_at, updated_at
)
SELECT NULL, roles.id, 'gateway-service',
       '$2y$10$qVW38jZXOKGDKeQfPxF6ZuhX7XOU/.96o5vY2kAF0N5qaiPi1fF26',
       TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM roles WHERE roles.name = 'GATEWAY_SERVICE';
