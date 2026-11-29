package ru.otus.ai.danilchenko.wallet;

final class ServiceOrderSql {
    static final String INSERT = """
            INSERT INTO service_orders(owner_id, payment_id, status) VALUES (:owner, :payment, 'PAID') RETURNING id
            """;
    static final String DETAILS = """
            SELECT o.id, o.owner_id, o.payment_id, o.status, w.pet_id, w.service_id,
                   w.service_name, w.booking_id, w.amount, w.currency, w.created_at
            FROM service_orders o JOIN wallet_transactions w ON w.id = o.payment_id
            WHERE o.owner_id = :owner
            """;
    static final String FIND = DETAILS + " AND o.id = :id";
    static final String PAGE = DETAILS + " ORDER BY o.id DESC LIMIT :limit OFFSET :offset";
    static final String COUNT = "SELECT count(*) FROM service_orders WHERE owner_id = :owner";
    static final String CHANGE = "UPDATE service_orders SET status = :status WHERE owner_id = :owner AND id = :id";
    static final String LAST_TRANSACTION = """
            SELECT id FROM wallet_transactions WHERE owner_id = :owner ORDER BY id DESC LIMIT 1
            """;
    static final String EVENT = """
            INSERT INTO service_order_events(order_id, previous_status, new_status, actor_role, actor_id, reason,
                                             balance_after, wallet_transaction_id, created_at)
            VALUES (:order, :previous, :next, :role, :actor, :reason, :balance, :transaction,
                    COALESCE(:at, clock_timestamp()))
            """;

    private ServiceOrderSql() {
    }
}
