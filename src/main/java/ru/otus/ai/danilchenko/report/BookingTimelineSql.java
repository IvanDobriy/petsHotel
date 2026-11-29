package ru.otus.ai.danilchenko.report;

final class BookingTimelineSql {
    static final String BOOKING = """
            SELECT b.id, b.pet_id, p.name AS pet_name, p.owner_id, b.room_id, r.code AS room_code,
                   b.check_in, b.check_out, b.status, b.total_price,
                   (SELECT CASE
                       WHEN e.previous_status IS NULL AND e.new_status = 'CREATED' THEN 'FROM_CREATION'
                       ELSE 'PARTIAL'
                    END
                    FROM booking_status_events e WHERE e.booking_id = b.id
                    ORDER BY e.id LIMIT 1) AS history_coverage
            FROM bookings b
            JOIN pets p ON p.id = b.pet_id
            JOIN rooms r ON r.id = b.room_id
            WHERE b.id = :booking
            """;

    static final String EVENTS = """
            SELECT e.created_at, 0 AS source_order, e.id, 'STATUS_CHANGE' AS type,
                   e.actor_role, e.actor_id, e.previous_status, e.new_status, e.reason,
                   NULL::bigint AS owner_id, NULL::bigint AS pet_id, NULL::bigint AS service_id,
                   NULL::varchar AS service_name, NULL::numeric AS amount, NULL::varchar AS currency,
                   NULL::bigint AS payment_id
            FROM booking_status_events e
            WHERE e.booking_id = :booking AND e.created_at >= :from AND e.created_at < :to
            UNION ALL
            SELECT w.created_at, 1, w.id, w.kind, w.actor_role, w.actor_id, NULL, NULL, NULL,
                   w.owner_id, w.pet_id, w.service_id, w.service_name, w.amount, w.currency, w.payment_id
            FROM wallet_transactions w
            WHERE w.booking_id = :booking AND w.kind IN ('PAYMENT', 'REFUND')
              AND w.created_at >= :from AND w.created_at < :to
            ORDER BY created_at, source_order, id
            """;

    static final String TOTALS = """
            SELECT currency,
                COALESCE(sum(amount) FILTER (WHERE kind = 'PAYMENT'), 0) AS paid,
                COALESCE(sum(amount) FILTER (WHERE kind = 'REFUND'), 0) AS refunded,
                COALESCE(sum(amount) FILTER (WHERE kind = 'PAYMENT' AND created_at >= :from AND created_at < :to), 0)
                    AS period_paid,
                COALESCE(sum(amount) FILTER (WHERE kind = 'REFUND' AND created_at >= :from AND created_at < :to), 0)
                    AS period_refunded
            FROM wallet_transactions
            WHERE booking_id = :booking AND kind IN ('PAYMENT', 'REFUND')
            GROUP BY currency
            ORDER BY currency
            """;

    private BookingTimelineSql() {
    }
}
