package ru.otus.ai.danilchenko.room;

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
public class JdbcRoomRepository implements RoomRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private final RoomRowMapper rowMapper = new RoomRowMapper();

    @Override
    public Optional<Room> findById(long id) {
        return jdbc.query(RoomSql.FIND_BY_ID, Map.of("id", id), rowMapper).stream().findFirst();
    }

    @Override
    public List<Room> findAll(int limit, long offset) {
        return jdbc.query(RoomSql.FIND_ALL, Map.of("limit", limit, "offset", offset), rowMapper);
    }

    @Override
    public long count() {
        return jdbc.queryForObject(RoomSql.COUNT, Map.of(), Long.class);
    }

    @Override
    public boolean deleteById(long id) {
        return jdbc.update(RoomSql.DELETE, Map.of("id", id)) > 0;
    }

    @Override
    public boolean existsById(long id) {
        return jdbc.queryForObject(RoomSql.EXISTS, Map.of("id", id), Boolean.class);
    }

    @Override
    public List<Room> findActiveByType(RoomType type, int limit, long offset) {
        return jdbc.query(RoomSql.FIND_ACTIVE, activeParameters(type).addValue("limit", limit).addValue("offset", offset), rowMapper);
    }

    @Override
    public long countActive(RoomType type) {
        return jdbc.queryForObject(RoomSql.COUNT_ACTIVE, activeParameters(type), Long.class);
    }

    @Override
    public Optional<Room> findActiveById(long id) {
        return jdbc.query(RoomSql.FIND_ACTIVE_BY_ID, Map.of("id", id), rowMapper).stream().findFirst();
    }

    @Override
    public Optional<Room> lockById(long id) {
        return jdbc.query(RoomSql.LOCK_BY_ID, Map.of("id", id), rowMapper).stream().findFirst();
    }

    @Override
    public boolean updateActive(long id, boolean active) {
        return jdbc.update(RoomSql.UPDATE_ACTIVE, Map.of("id", id, "active", active)) > 0;
    }

    @Override
    public Room save(Room entity) {
        var parameters = new MapSqlParameterSource()
                .addValue("code", entity.code())
                .addValue("type", entity.type().name())
                .addValue("capacity", entity.capacity())
                .addValue("dailyPrice", entity.dailyPrice())
                .addValue("active", entity.active());

        if (entity.id() == null) {
            var keyHolder = new GeneratedKeyHolder();
            jdbc.update(RoomSql.INSERT, parameters, keyHolder, new String[]{"id"});
            return findById(keyHolder.getKey().longValue()).orElseThrow();
        }

        parameters.addValue("id", entity.id());
        return jdbc.query(RoomSql.UPDATE, parameters, rowMapper).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Room %d not found".formatted(entity.id())));
    }

    private MapSqlParameterSource activeParameters(RoomType type) {
        return new MapSqlParameterSource("type", type == null ? null : type.name());
    }
}
