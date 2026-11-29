package ru.otus.ai.danilchenko.user;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;

@Repository
@RequiredArgsConstructor
public class JdbcUserRepository implements UserRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private final UserRowMapper rowMapper = new UserRowMapper();

    @Override
    public Optional<User> findById(long id) {
        return jdbc.query(UserSql.FIND_BY_ID, Map.of("id", id), rowMapper).stream().findFirst();
    }

    @Override
    public List<User> findAll(int limit, long offset) {
        return jdbc.query(UserSql.FIND_ALL, Map.of("limit", limit, "offset", offset), rowMapper);
    }

    @Override
    public long count() {
        return jdbc.queryForObject(UserSql.COUNT, Map.of(), Long.class);
    }

    @Override
    public User save(User user) {
        var parameters = new MapSqlParameterSource()
                .addValue("email", user.email())
                .addValue("name", user.name());

        if (user.id() == null) {
            var keyHolder = new GeneratedKeyHolder();
            jdbc.update(UserSql.INSERT, parameters, keyHolder, new String[]{"id"});
            return findById(keyHolder.getKey().longValue()).orElseThrow();
        }

        parameters.addValue("id", user.id());
        return jdbc.query(UserSql.UPDATE, parameters, rowMapper).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("User %d not found".formatted(user.id())));
    }

    @Override
    public boolean deleteById(long id) {
        return jdbc.update(UserSql.DELETE, Map.of("id", id)) > 0;
    }

    @Override
    public boolean existsByEmail(String email) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                UserSql.EXISTS_BY_EMAIL, Map.of("email", email), Boolean.class));
    }
}
