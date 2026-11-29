package ru.otus.ai.danilchenko.wallet;

final class CatalogSql {
    static final String ACTIVE = "SELECT * FROM hotel_services WHERE active ORDER BY id";
    static final String LOCK = "SELECT * FROM hotel_services WHERE id = :id FOR SHARE";
    static final String INSERT = """
            INSERT INTO hotel_services(name, description, price, currency, active, booking_required)
            VALUES (:name, :description, :price, :currency, :active, :bookingRequired) RETURNING *
            """;
    static final String UPDATE = """
            UPDATE hotel_services SET name = :name, description = :description, price = :price,
                currency = :currency, active = :active, booking_required = :bookingRequired
            WHERE id = :id RETURNING *
            """;

    private CatalogSql() {
    }
}
