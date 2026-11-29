CREATE TABLE booking_status_events (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id) ON DELETE RESTRICT,
    previous_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,
    actor_role VARCHAR(10) NOT NULL CHECK (actor_role IN ('OWNER', 'STAFF', 'SYSTEM')),
    actor_id VARCHAR(254) NOT NULL,
    reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    CHECK (previous_status IS NULL OR previous_status <> new_status),
    CHECK (previous_status IS NOT NULL OR new_status = 'CREATED'),
    CHECK (reason IS NULL OR new_status = 'CANCELLED')
);
CREATE INDEX booking_status_events_booking_idx ON booking_status_events(booking_id, id);
