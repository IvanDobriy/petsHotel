package ru.otus.ai.danilchenko.report;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.otus.ai.danilchenko.auth.Actor;
import ru.otus.ai.danilchenko.booking.BookingStatus;
import ru.otus.ai.danilchenko.report.dto.BookingTimelineReport.*;

@Repository
@RequiredArgsConstructor
class BookingTimelineRepository {
    private final NamedParameterJdbcTemplate jdbc;

    Optional<BookingSnapshot> booking(long id) {
        return jdbc.query(BookingTimelineSql.BOOKING, Map.of("booking", id), (rs, row) -> {
            var details = new BookingDetails(rs.getLong("id"), rs.getLong("pet_id"), rs.getString("pet_name"),
                    rs.getLong("room_id"), rs.getString("room_code"), rs.getObject("check_in", LocalDate.class),
                    rs.getObject("check_out", LocalDate.class), BookingStatus.valueOf(rs.getString("status")),
                    rs.getBigDecimal("total_price"));
            var coverage = rs.getString("history_coverage");
            return new BookingSnapshot(details, rs.getObject("owner_id", Long.class),
                    coverage == null ? HistoryCoverage.NO_EVENTS : HistoryCoverage.valueOf(coverage));
        }).stream().findFirst();
    }

    List<Event> events(long booking, Instant from, Instant to) {
        return jdbc.query(BookingTimelineSql.EVENTS, parameters(booking, from, to), (rs, row) -> {
            var previous = rs.getString("previous_status");
            var next = rs.getString("new_status");
            return new Event(rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                    EventType.valueOf(rs.getString("type")), rs.getLong("id"),
                    Actor.Role.valueOf(rs.getString("actor_role")), rs.getString("actor_id"),
                    previous == null ? null : BookingStatus.valueOf(previous),
                    next == null ? null : BookingStatus.valueOf(next), rs.getString("reason"),
                    rs.getObject("owner_id", Long.class), rs.getObject("pet_id", Long.class),
                    rs.getObject("service_id", Long.class), rs.getString("service_name"), rs.getBigDecimal("amount"),
                    rs.getString("currency"), rs.getObject("payment_id", Long.class));
        });
    }

    List<CurrencySplit> totals(long booking, Instant from, Instant to) {
        return jdbc.query(BookingTimelineSql.TOTALS, parameters(booking, from, to), (rs, row) -> {
            var currency = rs.getString("currency");
            return new CurrencySplit(
                    totals(currency, rs.getBigDecimal("period_paid"), rs.getBigDecimal("period_refunded")),
                    totals(currency, rs.getBigDecimal("paid"), rs.getBigDecimal("refunded")));
        });
    }

    private CurrencyTotals totals(String currency, BigDecimal paid, BigDecimal refunded) {
        return new CurrencyTotals(currency, paid.setScale(2), refunded.setScale(2), paid.subtract(refunded).setScale(2));
    }

    private Map<String, Object> parameters(long booking, Instant from, Instant to) {
        return Map.of("booking", booking, "from", postgresBoundary(from), "to", postgresBoundary(to));
    }

    private OffsetDateTime postgresBoundary(Instant instant) {
        // PostgreSQL stores microseconds. Ceil both bounds to preserve the half-open interval.
        return instant.plusNanos((1_000 - instant.getNano() % 1_000) % 1_000).atOffset(ZoneOffset.UTC);
    }

    record BookingSnapshot(BookingDetails details, Long ownerId, HistoryCoverage coverage) {
    }

    record CurrencySplit(CurrencyTotals period, CurrencyTotals lifetime) {
    }
}
