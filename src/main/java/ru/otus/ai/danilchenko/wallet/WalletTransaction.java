package ru.otus.ai.danilchenko.wallet;

import java.math.BigDecimal;
import java.time.Instant;
import ru.otus.ai.danilchenko.auth.Actor;

public record WalletTransaction(long id, long ownerId, Kind kind, BigDecimal amount, String currency,
                                BigDecimal balanceAfter, Actor.Role actorRole, String actorId,
                                Long serviceId, String serviceName, Long petId, Long bookingId,
                                Long paymentId, Instant createdAt) {
    public enum Kind { TOP_UP, PAYMENT, REFUND }
}
