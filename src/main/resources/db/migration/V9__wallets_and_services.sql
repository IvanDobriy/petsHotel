CREATE TABLE hotel_services (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    price NUMERIC(16,2) NOT NULL CHECK (price > 0),
    currency VARCHAR(3) NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    active BOOLEAN NOT NULL,
    booking_required BOOLEAN NOT NULL
);

CREATE TABLE wallets (
    owner_id BIGINT PRIMARY KEY REFERENCES owners(id) ON DELETE RESTRICT,
    currency VARCHAR(3) NOT NULL CHECK (currency ~ '^[A-Z]{3}$'),
    balance NUMERIC(16,2) NOT NULL DEFAULT 0 CHECK (balance >= 0)
);

CREATE TABLE wallet_transactions (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES wallets(owner_id) ON DELETE RESTRICT,
    kind VARCHAR(10) NOT NULL CHECK (kind IN ('TOP_UP', 'PAYMENT', 'REFUND')),
    amount NUMERIC(16,2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL,
    balance_after NUMERIC(16,2) NOT NULL CHECK (balance_after >= 0),
    actor_role VARCHAR(10) NOT NULL CHECK (actor_role IN ('OWNER', 'STAFF', 'SYSTEM')),
    actor_id VARCHAR(254) NOT NULL,
    service_id BIGINT REFERENCES hotel_services(id) ON DELETE RESTRICT,
    service_name VARCHAR(255),
    pet_id BIGINT REFERENCES pets(id) ON DELETE RESTRICT,
    booking_id BIGINT REFERENCES bookings(id) ON DELETE RESTRICT,
    payment_id BIGINT,
    idempotency_key VARCHAR(128) NOT NULL,
    request_signature TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    UNIQUE (owner_id, idempotency_key),
    UNIQUE (owner_id, id),
    FOREIGN KEY (owner_id, payment_id) REFERENCES wallet_transactions(owner_id, id) ON DELETE RESTRICT,
    CHECK ((kind = 'TOP_UP' AND service_id IS NULL AND service_name IS NULL
               AND pet_id IS NULL AND booking_id IS NULL AND payment_id IS NULL)
        OR (kind = 'PAYMENT' AND service_id IS NOT NULL AND service_name IS NOT NULL
               AND pet_id IS NOT NULL AND payment_id IS NULL)
        OR (kind = 'REFUND' AND service_id IS NOT NULL AND service_name IS NOT NULL
               AND pet_id IS NOT NULL AND payment_id IS NOT NULL))
);
CREATE INDEX wallet_transactions_booking_idx ON wallet_transactions(booking_id, id);
CREATE INDEX wallet_transactions_refund_idx ON wallet_transactions(owner_id, payment_id);
