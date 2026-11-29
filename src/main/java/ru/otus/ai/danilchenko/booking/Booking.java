package ru.otus.ai.danilchenko.booking;

import java.time.Instant;
import java.time.LocalDate;
import java.math.BigDecimal;

public record Booking(
        Long id,
        Long petId,
        Long roomId,
        LocalDate checkIn,
        LocalDate checkOut,
        BookingStatus status,
        BigDecimal totalPrice,
        Instant createdAt,
        Instant updatedAt
) {
}
