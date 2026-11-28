-- Audit timestamps for routes. Existing rows get the migration time.
ALTER TABLE api_routes
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now();
