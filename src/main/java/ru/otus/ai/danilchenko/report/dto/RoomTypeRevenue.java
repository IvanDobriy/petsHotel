package ru.otus.ai.danilchenko.report.dto;

import java.math.BigDecimal;
import ru.otus.ai.danilchenko.room.RoomType;

public record RoomTypeRevenue(
        RoomType type, int bookingsCount, BigDecimal revenue
) {
}
