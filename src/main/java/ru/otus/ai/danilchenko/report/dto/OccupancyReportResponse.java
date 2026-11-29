package ru.otus.ai.danilchenko.report.dto;

import java.time.LocalDate;
import java.math.BigDecimal;

public record OccupancyReportResponse(
        LocalDate from, LocalDate to,
        int totalRooms, int totalRoomNights, int bookedRoomNights, BigDecimal occupancyPercent
) {
}
