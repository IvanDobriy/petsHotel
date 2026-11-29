package ru.otus.ai.danilchenko.report.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import ru.otus.ai.danilchenko.auth.Actor;

public record OwnerWalletReport(Summary summary, List<Purchase> services, List<Event> events) {
    public record Summary(long ownerId, String ownerName, Instant from, Instant to, String currency,
                          BigDecimal openingBalance, BigDecimal topUps, BigDecimal paid,
                          BigDecimal refunded, BigDecimal netSpent, BigDecimal closingBalance) {
    }

    public record Purchase(long paymentId, Long orderId, Instant paidAt, long petId, String petName,
                           Long bookingId, long serviceId, String serviceName, BigDecimal paid,
                           BigDecimal periodRefunded, BigDecimal refundedToEnd, String statusAtEnd) {
    }

    public enum EventType { TOP_UP, PAYMENT, ACCEPTED, CANCELLED, REFUND }

    public record Event(Instant timestamp, EventType type, long sourceId, Actor.Role actorRole, String actorId,
                        Long orderId, Long paymentId, Long petId, String petName, Long bookingId, Long serviceId,
                        String serviceName, BigDecimal balanceChange, BigDecimal balanceAfter, String reason) {
    }
}
