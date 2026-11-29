package ru.otus.ai.danilchenko.pet;

final class PetSql {
    static final String FIND_BY_ID = "SELECT * FROM pets WHERE id = :id";
    static final String FIND_ALL = "SELECT * FROM pets ORDER BY id LIMIT :limit OFFSET :offset";
    static final String COUNT = "SELECT count(*) FROM pets";
    static final String DELETE = "DELETE FROM pets WHERE id = :id";
    static final String EXISTS = "SELECT EXISTS (SELECT 1 FROM pets WHERE id = :id)";
    static final String EXISTS_BY_OWNER_PHONE_AND_NAME = "SELECT EXISTS (SELECT 1 FROM pets WHERE owner_phone = :ownerPhone AND name = :name)";
    static final String LOCK_BY_ID = "SELECT * FROM pets WHERE id = :id FOR UPDATE";
    static final String INSERT = """
            INSERT INTO pets (owner_id, owner_name, owner_phone, name, species, breed, birth_date, notes)
            VALUES (:ownerId, :ownerName, :ownerPhone, :name, :species, :breed, :birthDate, :notes)
            """;
    static final String UPDATE = """
            UPDATE pets SET owner_id = :ownerId, owner_name = :ownerName, owner_phone = :ownerPhone, name = :name, species = :species, breed = :breed, birth_date = :birthDate, notes = :notes, updated_at = statement_timestamp()
            WHERE id = :id
            RETURNING *
            """;

    private PetSql() {
    }
}
