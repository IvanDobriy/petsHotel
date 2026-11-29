package ru.otus.ai.danilchenko.report;

final class ReportSql {
    static final String ROOM_TOTALS = """
            SELECT count(*) AS total_rooms, COALESCE(sum(capacity), 0) AS total_capacity
            FROM rooms WHERE active
            """;
    static final String BOOKED_NIGHTS = """
            SELECT COALESCE(sum(GREATEST(LEAST(check_out, :to) - GREATEST(check_in, :from), 0)), 0)
            FROM bookings
            WHERE status IN ('CREATED','CONFIRMED','CHECKED_IN','CHECKED_OUT')
              AND check_in < :to AND check_out > :from
            """;
    static final String REVENUE = """
            SELECT r.type, count(b.id) AS bookings_count, COALESCE(sum(b.total_price), 0) AS revenue
            FROM bookings b JOIN rooms r ON r.id = b.room_id
            WHERE b.status IN ('CONFIRMED','CHECKED_IN','CHECKED_OUT')
              AND b.check_in < :to AND b.check_out > :from
            GROUP BY r.type ORDER BY r.type
            """;
    static final String UTILIZATION = """
            SELECT r.id, r.code, r.type, count(b.id) AS bookings_count,
                   COALESCE(sum(GREATEST(LEAST(b.check_out, :to) - GREATEST(b.check_in, :from), 0))
                       FILTER (WHERE b.id IS NOT NULL), 0) AS booked_nights,
                   COALESCE(sum(b.total_price), 0) AS revenue
            FROM rooms r
            LEFT JOIN bookings b ON b.room_id = r.id
              AND b.status IN ('CONFIRMED','CHECKED_IN','CHECKED_OUT')
              AND b.check_in < :to AND b.check_out > :from
            WHERE r.active
            GROUP BY r.id, r.code, r.type
            ORDER BY r.code LIMIT :limit OFFSET :offset
            """;
    static final String ACTIVE_ROOM_COUNT = "SELECT count(*) FROM rooms WHERE active";
    static final String STATUS_SUMMARY = """
            SELECT status, count(*) AS cnt
            FROM bookings
            WHERE check_in < :to AND check_out > :from
            GROUP BY status
            """;
    static final String PET_HISTORY = """
            SELECT b.id, r.code, b.check_in, b.check_out, b.status, b.total_price
            FROM bookings b JOIN rooms r ON r.id = b.room_id
            WHERE b.pet_id = :petId AND b.check_in < :to AND b.check_out > :from
            ORDER BY b.check_in DESC, b.id DESC
            """;

    private ReportSql() {
    }
}
