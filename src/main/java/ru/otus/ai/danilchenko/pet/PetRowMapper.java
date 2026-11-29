package ru.otus.ai.danilchenko.pet;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.springframework.jdbc.core.RowMapper;

public class PetRowMapper implements RowMapper<Pet> {
    @Override
    public Pet mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Pet(
                rs.getLong("id"),
                rs.getObject("owner_id", Long.class),
                rs.getString("owner_name"),
                rs.getString("owner_phone"),
                rs.getString("name"),
                PetSpecies.valueOf(rs.getString("species")),
                rs.getString("breed"),
                rs.getObject("birth_date", LocalDate.class),
                rs.getString("notes"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }
}
