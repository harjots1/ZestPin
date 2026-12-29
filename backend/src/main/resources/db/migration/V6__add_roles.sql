-- Everyone who already has an account created their restaurant, so they are its owner.
ALTER TABLE accounts ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'OWNER'
    CHECK (role IN ('OWNER', 'MANAGER', 'STAFF'));

-- From now on, every new account must say its role.
ALTER TABLE accounts ALTER COLUMN role DROP DEFAULT;
