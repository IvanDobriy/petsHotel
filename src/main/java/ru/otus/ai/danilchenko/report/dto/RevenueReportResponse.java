package ru.otus.ai.danilchenko.report.dto;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

public record RevenueReportResponse(
        LocalDate from, LocalDate to, BigDecimal totalRevenue,
        List<RoomTypeRevenue> byRoomType
) {
}
