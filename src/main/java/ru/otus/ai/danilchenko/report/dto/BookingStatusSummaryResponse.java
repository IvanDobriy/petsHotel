package ru.otus.ai.danilchenko.report.dto;

import java.time.LocalDate;
import java.util.Map;
import ru.otus.ai.danilchenko.booking.BookingStatus;

public record BookingStatusSummaryResponse(
        LocalDate from, LocalDate to, Map<BookingStatus, Integer> countsByStatus, int total
) {
}
