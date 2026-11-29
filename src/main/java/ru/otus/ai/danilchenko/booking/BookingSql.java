package ru.otus.ai.danilchenko.booking;

final class BookingSql {
    static final String FIND_BY_ID = "SELECT * FROM bookings WHERE id = :id";
    static final String FIND_ALL = "SELECT * FROM bookings ORDER BY id LIMIT :limit OFFSET :offset";
    static final String COUNT = "SELECT count(*) FROM bookings";
    static final String DELETE = "DELETE FROM bookings WHERE id = :id";
    static final String EXISTS = "SELECT EXISTS (SELECT 1 FROM bookings WHERE id = :id)";
    static final String FIND_OVERLAPPING = """
            SELECT * FROM bookings
            WHERE room_id = :roomId
            AND status NOT IN ('CANCELLED','CHECKED_OUT')
            AND check_in < :checkOut
            AND check_out > :checkIn
            ORDER BY id
            """;
    static final String COUNT_OVERLAPPING = """
            SELECT count(*) FROM bookings
            WHERE room_id = :roomId
            AND status NOT IN ('CANCELLED','CHECKED_OUT')
            AND check_in < :checkOut
            AND check_out > :checkIn
            """;
    static final String LOCK_BY_ID = "SELECT * FROM bookings WHERE id = :id FOR UPDATE";
    static final String HAS_ACTIVE_BY_PET = """
            SELECT EXISTS (SELECT 1 FROM bookings
            WHERE pet_id = :petId
            AND status NOT IN ('CANCELLED','CHECKED_OUT'))
            """;
    static final String FIND_BY_PET = "SELECT * FROM bookings WHERE pet_id = :petId ORDER BY id LIMIT :limit OFFSET :offset";
    static final String COUNT_BY_PET = "SELECT count(*) FROM bookings WHERE pet_id = :petId";
    static final String FIND_BY_ROOM = "SELECT * FROM bookings WHERE room_id = :roomId ORDER BY id LIMIT :limit OFFSET :offset";
    static final String COUNT_BY_ROOM = "SELECT count(*) FROM bookings WHERE room_id = :roomId";
    static final String INSERT = """
            INSERT INTO bookings (pet_id, room_id, check_in, check_out, status, total_price)
            VALUES (:petId, :roomId, :checkIn, :checkOut, :status, :totalPrice)
            """;
    static final String UPDATE = """
            UPDATE bookings SET pet_id = :petId, room_id = :roomId, check_in = :checkIn, check_out = :checkOut, status = :status, total_price = :totalPrice, updated_at = statement_timestamp()
            WHERE id = :id
            RETURNING *
            """;

    static final String INSERT_STATUS_EVENT = """
            INSERT INTO booking_status_events(booking_id, previous_status, new_status, actor_role, actor_id, reason)
            VALUES (:id, :previous, :next, :role, :actor, :reason)
            """;
    static final String FIND_STATUS_HISTORY = """
            SELECT * FROM booking_status_events WHERE booking_id = :id ORDER BY id
            """;

    private BookingSql() {
    }
}
