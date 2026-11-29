package ru.otus.ai.danilchenko.room.dto;

import java.time.Instant;
import java.math.BigDecimal;
import ru.otus.ai.danilchenko.room.RoomType;

public record RoomResponse(
        Long id,
        String code,
        RoomType type,
        int capacity,
        BigDecimal dailyPrice,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
