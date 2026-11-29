package ru.otus.ai.danilchenko.report.dto;

import java.math.BigDecimal;
import ru.otus.ai.danilchenko.room.RoomType;

public record RoomUtilizationResponse(
        Long roomId, String code, RoomType type, int bookingsCount,
        int bookedNights, BigDecimal revenue, BigDecimal utilizationPercent
) {
}
