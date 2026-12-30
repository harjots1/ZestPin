-- One row for every sale or expense that was added, changed or removed.
-- The email is copied here, so the history still makes sense after a person is removed.
CREATE TABLE audit_log (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    restaurant_id BIGINT NOT NULL REFERENCES restaurants (id),
    happened_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    actor_email   VARCHAR(254) NOT NULL,
    actor_role    VARCHAR(20) NOT NULL,
    action        VARCHAR(20) NOT NULL CHECK (action IN ('ADDED', 'CHANGED', 'REMOVED')),
    subject       VARCHAR(20) NOT NULL CHECK (subject IN ('SALES', 'EXPENSE')),
    old_values    JSONB,
    new_values    JSONB,
    CHECK ((action = 'ADDED') = (old_values IS NULL)),
    CHECK ((action = 'REMOVED') = (new_values IS NULL))
);

CREATE INDEX idx_audit_log_restaurant ON audit_log (restaurant_id, id DESC);

-- History that can be edited proves nothing, so the database refuses to change it.
CREATE FUNCTION refuse_audit_log_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only';
END;
$$;

CREATE TRIGGER audit_log_is_append_only
    BEFORE UPDATE OR DELETE OR TRUNCATE ON audit_log
    FOR EACH STATEMENT EXECUTE FUNCTION refuse_audit_log_change();
