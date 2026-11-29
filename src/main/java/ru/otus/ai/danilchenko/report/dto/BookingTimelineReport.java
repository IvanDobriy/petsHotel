package ru.otus.ai.danilchenko.report.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import ru.otus.ai.danilchenko.auth.Actor;
import ru.otus.ai.danilchenko.booking.BookingStatus;

public record BookingTimelineReport(
        BookingDetails booking,
        Instant from,
        Instant to,
        HistoryCoverage statusHistory,
        List<CurrencyTotals> periodTotals,
        List<CurrencyTotals> lifetimeTotals,
        List<Event> events
) {
    public record BookingDetails(long bookingId, long petId, String petName, long roomId, String roomCode,
                                 LocalDate checkIn, LocalDate checkOut, BookingStatus currentStatus,
                                 BigDecimal lodgingPrice) {
    }

    public enum HistoryCoverage { NO_EVENTS, PARTIAL, FROM_CREATION }

    public enum EventType { STATUS_CHANGE, PAYMENT, REFUND }

    public record CurrencyTotals(String currency, BigDecimal paid, BigDecimal refunded, BigDecimal net) {
    }

    public record Event(Instant timestamp, EventType type, long sourceId, Actor.Role actorRole, String actorId,
                        BookingStatus previousStatus, BookingStatus newStatus, String reason, Long ownerId,
                        Long petId, Long serviceId, String serviceName, BigDecimal amount, String currency,
                        Long paymentId) {
    }
}
