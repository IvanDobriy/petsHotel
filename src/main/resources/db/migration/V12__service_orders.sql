CREATE TABLE service_orders (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    payment_id BIGINT NOT NULL UNIQUE,
    status VARCHAR(12) NOT NULL CHECK (status IN ('PAID', 'ACCEPTED', 'CANCELLED')),
    FOREIGN KEY (owner_id, payment_id) REFERENCES wallet_transactions(owner_id, id) ON DELETE RESTRICT
);
CREATE INDEX service_orders_owner_idx ON service_orders(owner_id, id);

CREATE TABLE service_order_events (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES service_orders(id) ON DELETE RESTRICT,
    previous_status VARCHAR(12),
    new_status VARCHAR(12) NOT NULL CHECK (new_status IN ('PAID', 'ACCEPTED', 'CANCELLED')),
    actor_role VARCHAR(10) NOT NULL CHECK (actor_role IN ('OWNER', 'STAFF', 'SYSTEM')),
    actor_id VARCHAR(254) NOT NULL,
    reason VARCHAR(500),
    balance_after NUMERIC(16,2) NOT NULL CHECK (balance_after >= 0),
    wallet_transaction_id BIGINT NOT NULL REFERENCES wallet_transactions(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    CHECK ((new_status = 'PAID' AND previous_status IS NULL)
        OR (new_status = 'ACCEPTED' AND previous_status IS NOT DISTINCT FROM 'PAID')
        OR (new_status = 'CANCELLED' AND previous_status IS NOT NULL AND previous_status IN ('PAID', 'ACCEPTED'))),
    CHECK ((new_status = 'CANCELLED' AND reason IS NOT NULL AND length(btrim(reason)) > 0)
        OR (new_status <> 'CANCELLED' AND reason IS NULL))
);
CREATE INDEX service_order_events_order_time_idx ON service_order_events(order_id, created_at, id);
CREATE INDEX wallet_transactions_owner_time_idx ON wallet_transactions(owner_id, created_at, id);
