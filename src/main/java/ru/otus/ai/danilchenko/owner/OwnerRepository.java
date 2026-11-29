package ru.otus.ai.danilchenko.owner;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OwnerRepository {
    private static final RowMapper<Owner> MAPPER = (rs, row) -> new Owner(rs.getLong("id"),
            rs.getString("name"), rs.getString("phone"), rs.getString("email"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant(),
            rs.getObject("updated_at", OffsetDateTime.class).toInstant());

    private final NamedParameterJdbcTemplate jdbc;

    public Owner create(String name, String phone, String email, String hash) {
        var owner = jdbc.queryForObject(OwnerSql.INSERT, Map.of("name", name, "phone", phone, "email", email), MAPPER);
        jdbc.update(OwnerSql.INSERT_ACCOUNT, Map.of("id", owner.id(), "hash", hash));
        return owner;
    }

    public Optional<Owner> find(long id) {
        return jdbc.query(OwnerSql.FIND, Map.of("id", id), MAPPER).stream().findFirst();
    }
}
