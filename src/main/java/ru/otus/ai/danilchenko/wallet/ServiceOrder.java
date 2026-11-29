package ru.otus.ai.danilchenko.wallet;

import java.math.BigDecimal;
import java.time.Instant;

public record ServiceOrder(long id, long ownerId, long paymentId, Status status, long petId,
                           long serviceId, String serviceName, Long bookingId, BigDecimal amount,
                           String currency, Instant paidAt) {
    public enum Status { PAID, ACCEPTED, CANCELLED }
}
