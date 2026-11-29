package ru.otus.ai.danilchenko.room;

final class RoomSql {
    static final String FIND_BY_ID = "SELECT * FROM rooms WHERE id = :id";
    static final String FIND_ALL = "SELECT * FROM rooms ORDER BY id LIMIT :limit OFFSET :offset";
    static final String COUNT = "SELECT count(*) FROM rooms";
    static final String DELETE = "DELETE FROM rooms WHERE id = :id";
    static final String EXISTS = "SELECT EXISTS (SELECT 1 FROM rooms WHERE id = :id)";
    static final String FIND_ACTIVE = """
            SELECT * FROM rooms
            WHERE active
            AND (CAST(:type AS varchar) IS NULL OR type = :type)
            ORDER BY id
            LIMIT :limit OFFSET :offset
            """;
    static final String COUNT_ACTIVE = "SELECT count(*) FROM rooms WHERE active AND (CAST(:type AS varchar) IS NULL OR type = :type)";
    static final String FIND_ACTIVE_BY_ID = "SELECT * FROM rooms WHERE id = :id AND active";
    static final String LOCK_BY_ID = "SELECT * FROM rooms WHERE id = :id FOR UPDATE";
    static final String UPDATE_ACTIVE = "UPDATE rooms SET active = :active, updated_at = statement_timestamp() WHERE id = :id";
    static final String INSERT = """
            INSERT INTO rooms (code, type, capacity, daily_price, active)
            VALUES (:code, :type, :capacity, :dailyPrice, :active)
            """;
    static final String UPDATE = """
            UPDATE rooms SET code = :code, type = :type, capacity = :capacity, daily_price = :dailyPrice, active = :active, updated_at = statement_timestamp()
            WHERE id = :id
            RETURNING *
            """;

    private RoomSql() {
    }
}
