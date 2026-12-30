-- One row per unused "forgot password" link. Only a hash of the link's secret is saved.
-- Removing an account removes its links too.
CREATE TABLE password_resets (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES accounts (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_password_resets_account ON password_resets (account_id);
CREATE INDEX idx_password_resets_expires ON password_resets (expires_at);
