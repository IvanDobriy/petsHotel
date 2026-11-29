package ru.otus.ai.danilchenko.wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.otus.ai.danilchenko.auth.Actor;
import ru.otus.ai.danilchenko.wallet.ServiceOrder.Status;

@Repository
@RequiredArgsConstructor
class ServiceOrderRepository {
    private static final RowMapper<ServiceOrder> ORDER = (rs, row) -> new ServiceOrder(
            rs.getLong("id"), rs.getLong("owner_id"), rs.getLong("payment_id"), Status.valueOf(rs.getString("status")),
            rs.getLong("pet_id"), rs.getLong("service_id"), rs.getString("service_name"),
            rs.getObject("booking_id", Long.class), rs.getBigDecimal("amount"), rs.getString("currency"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant());

    private final NamedParameterJdbcTemplate jdbc;

    void recordPurchase(WalletTransaction payment, Actor actor) {
        long order = jdbc.queryForObject(ServiceOrderSql.INSERT,
                Map.of("owner", payment.ownerId(), "payment", payment.id()), Long.class);
        event(order, null, Status.PAID, actor, null, payment.balanceAfter(), payment.id(), payment.createdAt());
    }

    Optional<ServiceOrder> find(long owner, long id) {
        return jdbc.query(ServiceOrderSql.FIND, Map.of("owner", owner, "id", id), ORDER).stream().findFirst();
    }

    List<ServiceOrder> page(long owner, int limit, long offset) {
        return jdbc.query(ServiceOrderSql.PAGE, Map.of("owner", owner, "limit", limit, "offset", offset), ORDER);
    }

    long count(long owner) {
        return jdbc.queryForObject(ServiceOrderSql.COUNT, Map.of("owner", owner), Long.class);
    }

    void transition(ServiceOrder order, Status next, Actor actor, String reason, BigDecimal balance) {
        jdbc.update(ServiceOrderSql.CHANGE, Map.of("owner", order.ownerId(), "id", order.id(), "status", next.name()));
        long transaction = jdbc.queryForObject(ServiceOrderSql.LAST_TRANSACTION,
                Map.of("owner", order.ownerId()), Long.class);
        event(order.id(), order.status(), next, actor, reason, balance, transaction, null);
    }

    private void event(long order, Status previous, Status next, Actor actor, String reason,
                       BigDecimal balance, long transaction, Instant time) {
        jdbc.update(ServiceOrderSql.EVENT, new MapSqlParameterSource()
                .addValue("order", order).addValue("previous", previous == null ? null : previous.name())
                .addValue("next", next.name()).addValue("role", actor.role().name()).addValue("actor", actor.id())
                .addValue("reason", reason).addValue("balance", balance).addValue("transaction", transaction)
                .addValue("at", time == null ? null : time.atOffset(ZoneOffset.UTC), java.sql.Types.TIMESTAMP_WITH_TIMEZONE));
    }
}
