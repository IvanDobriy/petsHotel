package ru.otus.ai.danilchenko.booking.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.math.BigDecimal;
import ru.otus.ai.danilchenko.booking.BookingStatus;

public record BookingResponse(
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
