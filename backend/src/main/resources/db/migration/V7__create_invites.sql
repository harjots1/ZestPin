-- One row per unused invite link. Only a hash of the link's secret is saved,
-- so someone who reads this table still can't use the links.
CREATE TABLE invites (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    restaurant_id BIGINT NOT NULL REFERENCES restaurants (id),
    role          VARCHAR(20) NOT NULL CHECK (role IN ('MANAGER', 'STAFF')),
    token_hash    VARCHAR(64) NOT NULL UNIQUE,
    expires_at    TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_invites_restaurant ON invites (restaurant_id);
CREATE INDEX idx_accounts_restaurant ON accounts (restaurant_id);
