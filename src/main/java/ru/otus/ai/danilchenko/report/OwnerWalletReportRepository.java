package ru.otus.ai.danilchenko.report;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.otus.ai.danilchenko.auth.Actor;
import ru.otus.ai.danilchenko.report.dto.OwnerWalletReport.*;

@Repository
@RequiredArgsConstructor
class OwnerWalletReportRepository {
    private final NamedParameterJdbcTemplate jdbc;

    Optional<Summary> summary(long owner, Instant from, Instant to) {
        return jdbc.query(OwnerWalletReportSql.SUMMARY, parameters(owner, from, to), (rs, row) -> {
            var paid = rs.getBigDecimal("paid").setScale(2);
            var refunded = rs.getBigDecimal("refunded").setScale(2);
            return new Summary(owner, rs.getString("name"), from, to, rs.getString("currency"),
                    rs.getBigDecimal("opening").setScale(2), rs.getBigDecimal("top_ups").setScale(2),
                    paid, refunded, paid.subtract(refunded), rs.getBigDecimal("closing").setScale(2));
        }).stream().findFirst();
    }

    List<Purchase> purchases(long owner, Instant from, Instant to) {
        return jdbc.query(OwnerWalletReportSql.PURCHASES, parameters(owner, from, to), (rs, row) -> {
            var status = rs.getString("new_status");
            return new Purchase(rs.getLong("payment_id"), number(rs, "order_id"), timestamp(rs), rs.getLong("pet_id"),
                    rs.getString("pet_name"), number(rs, "booking_id"), rs.getLong("service_id"),
                    rs.getString("service_name"), rs.getBigDecimal("amount"), rs.getBigDecimal("in_period").setScale(2),
                    rs.getBigDecimal("to_end").setScale(2), status == null ? "UNKNOWN" : status);
        });
    }

    List<Event> events(long owner, Instant from, Instant to) {
        return jdbc.query(OwnerWalletReportSql.EVENTS, parameters(owner, from, to), (rs, row) ->
                new Event(timestamp(rs), EventType.valueOf(rs.getString("type")), rs.getLong("id"),
                        Actor.Role.valueOf(rs.getString("actor_role")), rs.getString("actor_id"), number(rs, "order_id"),
                        number(rs, "payment_id"), number(rs, "pet_id"), rs.getString("pet_name"), number(rs, "booking_id"),
                        number(rs, "service_id"), rs.getString("service_name"), rs.getBigDecimal("balance_change").setScale(2),
                        rs.getBigDecimal("balance_after"), rs.getString("reason")));
    }

    private Instant timestamp(ResultSet rs) throws SQLException {
        return rs.getObject("created_at", OffsetDateTime.class).toInstant();
    }

    private Long number(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, Long.class);
    }

    private Map<String, Object> parameters(long owner, Instant from, Instant to) {
        return Map.of("owner", owner, "from", ReportTime.postgresBoundary(from), "to", ReportTime.postgresBoundary(to));
    }
}
