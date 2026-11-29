package ru.otus.ai.danilchenko.user;

final class UserSql {
    static final String FIND_BY_ID = "SELECT * FROM users WHERE id = :id";
    static final String FIND_ALL = "SELECT * FROM users ORDER BY id LIMIT :limit OFFSET :offset";
    static final String COUNT = "SELECT count(*) FROM users";
    static final String INSERT = "INSERT INTO users (email, name) VALUES (:email, :name)";
    static final String UPDATE = """
            UPDATE users SET email = :email, name = :name, updated_at = statement_timestamp()
            WHERE id = :id
            RETURNING *
            """;
    static final String DELETE = "DELETE FROM users WHERE id = :id";
    static final String EXISTS_BY_EMAIL = "SELECT EXISTS (SELECT 1 FROM users WHERE email = :email)";

    private UserSql() {
    }
}
