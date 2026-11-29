package ru.otus.ai.danilchenko.room;

import java.time.Instant;
import java.math.BigDecimal;

public record Room(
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
