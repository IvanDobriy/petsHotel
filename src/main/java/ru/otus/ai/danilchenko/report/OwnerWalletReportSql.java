package ru.otus.ai.danilchenko.report;

final class OwnerWalletReportSql {
    static final String SUMMARY = """
            SELECT w.owner_id, o.name, w.currency,
                   COALESCE((SELECT balance_after FROM wallet_transactions
                       WHERE owner_id = :owner AND created_at < :from ORDER BY created_at DESC, id DESC LIMIT 1), 0) AS opening,
                   COALESCE((SELECT balance_after FROM wallet_transactions
                       WHERE owner_id = :owner AND created_at < :to ORDER BY created_at DESC, id DESC LIMIT 1), 0) AS closing,
                   amounts.top_ups, amounts.paid, amounts.refunded
            FROM wallets w JOIN owners o ON o.id = w.owner_id
            CROSS JOIN LATERAL (
                SELECT COALESCE(sum(amount) FILTER (WHERE kind = 'TOP_UP'), 0) AS top_ups,
                       COALESCE(sum(amount) FILTER (WHERE kind = 'PAYMENT'), 0) AS paid,
                       COALESCE(sum(amount) FILTER (WHERE kind = 'REFUND'), 0) AS refunded
                FROM wallet_transactions
                WHERE owner_id = w.owner_id AND created_at >= :from AND created_at < :to
            ) amounts
            WHERE w.owner_id = :owner
            """;

    static final String PURCHASES = """
            WITH affected AS (
                SELECT CASE WHEN kind = 'PAYMENT' THEN id ELSE payment_id END AS payment_id
                FROM wallet_transactions
                WHERE owner_id = :owner AND created_at >= :from AND created_at < :to AND kind IN ('PAYMENT','REFUND')
                UNION
                SELECT o.payment_id
                FROM service_orders o JOIN service_order_events e ON e.order_id = o.id
                WHERE o.owner_id = :owner AND e.created_at >= :from AND e.created_at < :to
            )
            SELECT p.id AS payment_id, p.created_at, p.pet_id, pet.name AS pet_name, p.booking_id, p.service_id,
                   p.service_name, p.amount, o.id AS order_id, last_status.new_status,
                   refunds.in_period, refunds.to_end
            FROM affected a JOIN wallet_transactions p ON p.id = a.payment_id AND p.owner_id = :owner
            JOIN pets pet ON pet.id = p.pet_id
            LEFT JOIN service_orders o ON o.payment_id = p.id
            LEFT JOIN LATERAL (
                SELECT e.new_status FROM service_order_events e
                WHERE e.order_id = o.id AND e.created_at < :to ORDER BY e.created_at DESC, e.id DESC LIMIT 1
            ) last_status ON true
            CROSS JOIN LATERAL (
                SELECT COALESCE(sum(amount) FILTER (WHERE created_at >= :from), 0) AS in_period,
                       COALESCE(sum(amount), 0) AS to_end
                FROM wallet_transactions WHERE owner_id = :owner AND payment_id = p.id AND kind = 'REFUND'
                  AND created_at < :to
            ) refunds
            ORDER BY p.created_at, p.id
            """;

    static final String EVENTS = """
            SELECT w.created_at, w.id, w.id AS wallet_sequence, 0 AS source_order, w.kind AS type,
                   w.actor_role, w.actor_id, o.id AS order_id,
                   CASE w.kind WHEN 'PAYMENT' THEN w.id ELSE w.payment_id END AS payment_id,
                   w.pet_id, pet.name AS pet_name, w.booking_id, w.service_id, w.service_name,
                   CASE WHEN w.kind = 'PAYMENT' THEN -w.amount ELSE w.amount END AS balance_change,
                   w.balance_after, NULL::varchar AS reason
            FROM wallet_transactions w
            LEFT JOIN pets pet ON pet.id = w.pet_id
            LEFT JOIN service_orders o ON o.payment_id = CASE w.kind WHEN 'PAYMENT' THEN w.id ELSE w.payment_id END
            WHERE w.owner_id = :owner AND w.created_at >= :from AND w.created_at < :to
            UNION ALL
            SELECT e.created_at, e.id, e.wallet_transaction_id, 1, e.new_status, e.actor_role, e.actor_id, o.id,
                   p.id, p.pet_id, pet.name, p.booking_id, p.service_id, p.service_name, 0, e.balance_after, e.reason
            FROM service_orders o JOIN service_order_events e ON e.order_id = o.id
            JOIN wallet_transactions p ON p.id = o.payment_id
            JOIN pets pet ON pet.id = p.pet_id
            WHERE o.owner_id = :owner AND e.new_status <> 'PAID' AND e.created_at >= :from AND e.created_at < :to
            ORDER BY created_at, wallet_sequence, source_order, id
            """;

    private OwnerWalletReportSql() {
    }
}
