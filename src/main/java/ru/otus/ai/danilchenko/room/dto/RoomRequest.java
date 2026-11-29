package ru.otus.ai.danilchenko.room.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import ru.otus.ai.danilchenko.room.RoomType;

public record RoomRequest(
        @NotBlank @Size(max = 20) String code,
        @NotNull RoomType type,
        @Positive int capacity,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal dailyPrice,
        Boolean active
) {
}
