package ru.otus.ai.danilchenko.owner;

final class OwnerSql {
    static final String INSERT = """
            INSERT INTO owners(name, phone, email) VALUES (:name, :phone, :email) RETURNING *
            """;
    static final String FIND = "SELECT * FROM owners WHERE id = :id";
    static final String INSERT_ACCOUNT = "INSERT INTO owner_accounts(owner_id, password_hash) VALUES (:id, :hash)";

    private OwnerSql() {
    }
}
