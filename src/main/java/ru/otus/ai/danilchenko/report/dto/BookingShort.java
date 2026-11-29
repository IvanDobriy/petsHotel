package ru.otus.ai.danilchenko.report.dto;

import java.time.LocalDate;
import java.math.BigDecimal;
import ru.otus.ai.danilchenko.booking.BookingStatus;

public record BookingShort(
        Long bookingId, String roomCode, LocalDate checkIn, LocalDate checkOut,
        BookingStatus status, BigDecimal totalPrice
) {
}
