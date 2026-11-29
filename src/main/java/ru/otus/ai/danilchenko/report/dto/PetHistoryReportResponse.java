package ru.otus.ai.danilchenko.report.dto;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

public record PetHistoryReportResponse(
        Long petId, String petName, LocalDate from, LocalDate to,
        List<BookingShort> bookings, BigDecimal totalSpent
) {
}
