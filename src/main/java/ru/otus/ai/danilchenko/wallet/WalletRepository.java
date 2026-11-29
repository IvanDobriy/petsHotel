package ru.otus.ai.danilchenko.wallet;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.otus.ai.danilchenko.auth.Actor;

@Repository
@RequiredArgsConstructor
public class WalletRepository {
    private static final RowMapper<Wallet> WALLET = (rs, row) -> new Wallet(
            rs.getLong("owner_id"), rs.getString("currency"), rs.getBigDecimal("balance"));

    private static final RowMapper<WalletTransaction> TRANSACTION = (rs, row) -> new WalletTransaction(rs.getLong("id"),
            rs.getLong("owner_id"), WalletTransaction.Kind.valueOf(rs.getString("kind")), rs.getBigDecimal("amount"),
            rs.getString("currency"), rs.getBigDecimal("balance_after"),
            Actor.Role.valueOf(rs.getString("actor_role")), rs.getString("actor_id"), rs.getObject("service_id", Long.class),
            rs.getString("service_name"), rs.getObject("pet_id", Long.class), rs.getObject("booking_id", Long.class),
            rs.getObject("payment_id", Long.class), rs.getObject("created_at", OffsetDateTime.class).toInstant());

    private final NamedParameterJdbcTemplate jdbc;

    public void create(long owner, String currency) {
        jdbc.update(WalletSql.CREATE, Map.of("owner", owner, "currency", currency));
    }

    Optional<Wallet> wallet(long owner, boolean lock) {
        return jdbc.query(lock ? WalletSql.LOCK : WalletSql.READ, Map.of("owner", owner), WALLET).stream().findFirst();
    }

    Optional<StoredRequest> request(long owner, String key) {
        return jdbc.query(WalletSql.FIND_KEY, Map.of("owner", owner, "key", key),
                (rs, row) -> new StoredRequest(rs.getString("request_signature"), TRANSACTION.mapRow(rs, row)))
                .stream().findFirst();
    }

    Optional<WalletTransaction> payment(long owner, long id) {
        return jdbc.query(WalletSql.FIND_PAYMENT, Map.of("owner", owner, "id", id), TRANSACTION).stream().findFirst();
    }

    BigDecimal refunded(long owner, long payment) {
        return jdbc.queryForObject(WalletSql.REFUNDED, Map.of("owner", owner, "payment", payment), BigDecimal.class);
    }

    List<WalletTransaction> history(long owner, int size, long offset) {
        return jdbc.query(WalletSql.HISTORY, Map.of("owner", owner, "limit", size, "offset", offset), TRANSACTION);
    }

    long count(long owner) {
        return jdbc.queryForObject(WalletSql.COUNT, Map.of("owner", owner), Long.class);
    }

    List<WalletTransaction> bookingHistory(long booking, Actor actor) {
        if (actor.role() == Actor.Role.STAFF) {
            return jdbc.query(WalletSql.BOOKING_HISTORY_STAFF, Map.of("booking", booking), TRANSACTION);
        }
        return jdbc.query(WalletSql.BOOKING_HISTORY_OWNER, Map.of("booking", booking, "owner", actor.ownerId()), TRANSACTION);
    }

    WalletTransaction append(Wallet wallet, WalletTransaction.Kind kind, BigDecimal amount, BigDecimal balanceAfter,
                             Actor actor, String key, String signature, Purchase purchase) {
        jdbc.update(WalletSql.BALANCE, Map.of("owner", wallet.ownerId(), "balance", balanceAfter));
        var params = new MapSqlParameterSource()
                .addValue("owner", wallet.ownerId()).addValue("kind", kind.name()).addValue("amount", amount)
                .addValue("currency", wallet.currency()).addValue("balance", balanceAfter)
                .addValue("role", actor.role().name()).addValue("actor", actor.id())
                .addValue("service", purchase.serviceId()).addValue("serviceName", purchase.serviceName())
                .addValue("pet", purchase.petId()).addValue("booking", purchase.bookingId())
                .addValue("payment", purchase.paymentId()).addValue("key", key).addValue("signature", signature);
        return jdbc.queryForObject(WalletSql.INSERT, params, TRANSACTION);
    }

    record StoredRequest(String signature, WalletTransaction transaction) {
    }

    record Purchase(Long serviceId, String serviceName, Long petId, Long bookingId, Long paymentId) {
    }
}
