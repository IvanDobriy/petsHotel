CREATE TABLE owners (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE pets ADD COLUMN owner_id BIGINT REFERENCES owners(id) ON DELETE RESTRICT;
CREATE INDEX pets_owner_id_idx ON pets(owner_id);

CREATE TABLE owner_accounts (
    owner_id BIGINT PRIMARY KEY REFERENCES owners(id) ON DELETE RESTRICT,
    password_hash TEXT NOT NULL
);

CREATE TABLE api_sessions (
    token_hash BYTEA PRIMARY KEY,
    actor_role VARCHAR(10) NOT NULL CHECK (actor_role IN ('OWNER', 'STAFF')),
    actor_id VARCHAR(254) NOT NULL,
    owner_id BIGINT REFERENCES owners(id) ON DELETE CASCADE,
    expires_at TIMESTAMPTZ NOT NULL,
    CHECK ((actor_role = 'OWNER') = (owner_id IS NOT NULL))
);
CREATE INDEX api_sessions_expiration_idx ON api_sessions(expires_at);
