package ru.otus.ai.danilchenko.wallet;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record ServiceRequest(@NotBlank @Size(max = 255) String name,
                                 @NotBlank @Size(max = 4000) String description,
                                 @NotNull @Positive @Digits(integer = 14, fraction = 2) BigDecimal price,
                                 @NotNull @Pattern(regexp = "[A-Z]{3}") String currency,
                                 @NotNull Boolean active, @NotNull Boolean bookingRequired) {
    }
