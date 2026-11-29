package ru.otus.ai.danilchenko.booking;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.otus.ai.danilchenko.auth.Actor;

@Repository
@RequiredArgsConstructor
public class BookingStatusHistoryRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public void append(long booking, BookingStatus previous, BookingStatus next, Actor actor, String reason) {
        jdbc.update(BookingSql.INSERT_STATUS_EVENT, new MapSqlParameterSource().addValue("id", booking)
                .addValue("previous", previous == null ? null : previous.name()).addValue("next", next.name())
                .addValue("role", actor.role().name()).addValue("actor", actor.id()).addValue("reason", reason));
    }

    public List<BookingStatusEvent> find(long booking) {
        return jdbc.query(BookingSql.FIND_STATUS_HISTORY, Map.of("id", booking), (rs, row) -> {
            var previous = rs.getString("previous_status");
            return new BookingStatusEvent(rs.getLong("id"), rs.getLong("booking_id"),
                    previous == null ? null : BookingStatus.valueOf(previous),
                    BookingStatus.valueOf(rs.getString("new_status")),
                    Actor.Role.valueOf(rs.getString("actor_role")), rs.getString("actor_id"), rs.getString("reason"),
                    rs.getObject("created_at", OffsetDateTime.class).toInstant());
        });
    }
}
