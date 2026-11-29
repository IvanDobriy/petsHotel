CREATE TABLE rooms (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(20) UNIQUE NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('STANDARD','COMFORT','LUX')),
    capacity INT NOT NULL CHECK (capacity > 0),
    daily_price NUMERIC(10,2) NOT NULL CHECK (daily_price > 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX rooms_active_idx ON rooms(active);
