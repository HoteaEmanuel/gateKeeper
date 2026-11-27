-- Header rules apply to either the request or the response, and do something
-- to the header: add it, set (overwrite) it, or remove it.
CREATE TYPE header_direction AS ENUM ('REQUEST', 'RESPONSE');
CREATE TYPE header_action    AS ENUM ('ADD', 'SET', 'REMOVE');

ALTER TABLE route_header_rules
    ADD COLUMN direction  header_direction NOT NULL,
    ADD COLUMN action     header_action    NOT NULL,
    ADD COLUMN created_at TIMESTAMPTZ      NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMPTZ      NOT NULL DEFAULT now();

-- A REMOVE rule has no value to apply.
ALTER TABLE route_header_rules ALTER COLUMN header_value DROP NOT NULL;
ALTER TABLE route_header_rules
    ADD CONSTRAINT chk_header_value_required
    CHECK (action = 'REMOVE' OR header_value IS NOT NULL);

CREATE INDEX idx_route_header_rules_route ON route_header_rules (route_id);
