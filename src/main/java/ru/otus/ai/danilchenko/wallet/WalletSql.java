package ru.otus.ai.danilchenko.wallet;

final class WalletSql {
    static final String CREATE = "INSERT INTO wallets(owner_id, currency) VALUES (:owner, :currency)";
    static final String READ = "SELECT * FROM wallets WHERE owner_id = :owner";
    static final String LOCK = "SELECT * FROM wallets WHERE owner_id = :owner FOR UPDATE";
    static final String BALANCE = "UPDATE wallets SET balance = :balance WHERE owner_id = :owner";
    static final String FIND_KEY = """
            SELECT * FROM wallet_transactions WHERE owner_id = :owner AND idempotency_key = :key
            """;
    static final String FIND_PAYMENT = """
            SELECT * FROM wallet_transactions WHERE owner_id = :owner AND id = :id AND kind = 'PAYMENT'
            """;
    static final String REFUNDED = """
            SELECT COALESCE(sum(amount), 0) FROM wallet_transactions
            WHERE owner_id = :owner AND payment_id = :payment AND kind = 'REFUND'
            """;
    static final String HISTORY = """
            SELECT * FROM wallet_transactions WHERE owner_id = :owner
            ORDER BY id DESC LIMIT :limit OFFSET :offset
            """;
    static final String COUNT = "SELECT count(*) FROM wallet_transactions WHERE owner_id = :owner";
    static final String BOOKING_HISTORY_STAFF = """
            SELECT * FROM wallet_transactions WHERE booking_id = :booking ORDER BY id
            """;
    static final String BOOKING_HISTORY_OWNER = """
            SELECT * FROM wallet_transactions WHERE booking_id = :booking AND owner_id = :owner ORDER BY id
            """;
    static final String INSERT = """
            INSERT INTO wallet_transactions(owner_id, kind, amount, currency, balance_after, actor_role, actor_id,
                service_id, service_name, pet_id, booking_id, payment_id, idempotency_key, request_signature)
            VALUES (:owner, :kind, :amount, :currency, :balance, :role, :actor,
                :service, :serviceName, :pet, :booking, :payment, :key, :signature)
            RETURNING *
            """;

    private WalletSql() {
    }
}
