-- Counts recent login tries for each email. Emails without an account are counted too,
-- so being locked out never reveals which emails have one.
CREATE TABLE login_attempts (
    email      VARCHAR(254) PRIMARY KEY,
    attempts   INTEGER NOT NULL,
    started_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_login_attempts_started ON login_attempts (started_at);
