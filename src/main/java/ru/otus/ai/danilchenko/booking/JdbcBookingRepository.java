package ru.otus.ai.danilchenko.booking;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;

@Repository
@RequiredArgsConstructor
public class JdbcBookingRepository implements BookingRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private final BookingRowMapper rowMapper = new BookingRowMapper();

    @Override
    public Optional<Booking> findById(long id) {
        return jdbc.query(BookingSql.FIND_BY_ID, Map.of("id", id), rowMapper).stream().findFirst();
    }

    @Override
    public List<Booking> findAll(int limit, long offset) {
        return jdbc.query(BookingSql.FIND_ALL, Map.of("limit", limit, "offset", offset), rowMapper);
    }

    @Override
    public long count() {
        return jdbc.queryForObject(BookingSql.COUNT, Map.of(), Long.class);
    }

    @Override
    public boolean deleteById(long id) {
        return jdbc.update(BookingSql.DELETE, Map.of("id", id)) > 0;
    }

    @Override
    public boolean existsById(long id) {
        return jdbc.queryForObject(BookingSql.EXISTS, Map.of("id", id), Boolean.class);
    }

    @Override
    public List<Booking> findOverlapping(long roomId, LocalDate checkIn, LocalDate checkOut) {
        return jdbc.query(BookingSql.FIND_OVERLAPPING, Map.of("roomId", roomId, "checkIn", checkIn, "checkOut", checkOut), rowMapper);
    }

    @Override
    public long countOverlapping(long roomId, LocalDate checkIn, LocalDate checkOut) {
        return jdbc.queryForObject(BookingSql.COUNT_OVERLAPPING, Map.of("roomId", roomId, "checkIn", checkIn, "checkOut", checkOut), Long.class);
    }

    @Override
    public Optional<Booking> lockById(long id) {
        return jdbc.query(BookingSql.LOCK_BY_ID, Map.of("id", id), rowMapper).stream().findFirst();
    }

    @Override
    public boolean hasActiveByPet(long petId) {
        return jdbc.queryForObject(BookingSql.HAS_ACTIVE_BY_PET, Map.of("petId", petId), Boolean.class);
    }

    @Override
    public List<Booking> findByPetId(long petId, int limit, long offset) {
        return jdbc.query(BookingSql.FIND_BY_PET, Map.of("petId", petId, "limit", limit, "offset", offset), rowMapper);
    }

    @Override
    public long countByPetId(long petId) {
        return jdbc.queryForObject(BookingSql.COUNT_BY_PET, Map.of("petId", petId), Long.class);
    }

    @Override
    public List<Booking> findByRoomId(long roomId, int limit, long offset) {
        return jdbc.query(BookingSql.FIND_BY_ROOM, Map.of("roomId", roomId, "limit", limit, "offset", offset), rowMapper);
    }

    @Override
    public long countByRoomId(long roomId) {
        return jdbc.queryForObject(BookingSql.COUNT_BY_ROOM, Map.of("roomId", roomId), Long.class);
    }

    @Override
    public Booking save(Booking entity) {
        var parameters = new MapSqlParameterSource()
                .addValue("petId", entity.petId())
                .addValue("roomId", entity.roomId())
                .addValue("checkIn", entity.checkIn())
                .addValue("checkOut", entity.checkOut())
                .addValue("status", entity.status().name())
                .addValue("totalPrice", entity.totalPrice());

        if (entity.id() == null) {
            var keyHolder = new GeneratedKeyHolder();
            jdbc.update(BookingSql.INSERT, parameters, keyHolder, new String[]{"id"});
            return findById(keyHolder.getKey().longValue()).orElseThrow();
        }

        parameters.addValue("id", entity.id());
        return jdbc.query(BookingSql.UPDATE, parameters, rowMapper).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Booking %d not found".formatted(entity.id())));
    }
}
