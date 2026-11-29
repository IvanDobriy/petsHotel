CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    pet_id BIGINT NOT NULL REFERENCES pets(id) ON DELETE RESTRICT,
    room_id BIGINT NOT NULL REFERENCES rooms(id) ON DELETE RESTRICT,
    check_in DATE NOT NULL,
    check_out DATE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('CREATED','CONFIRMED','CHECKED_IN','CHECKED_OUT','CANCELLED')),
    total_price NUMERIC(10,2) NOT NULL CHECK (total_price > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (check_out > check_in)
);
CREATE INDEX bookings_room_dates_idx ON bookings(room_id, check_in, check_out);
CREATE INDEX bookings_pet_idx ON bookings(pet_id);
CREATE INDEX bookings_status_idx ON bookings(status);
