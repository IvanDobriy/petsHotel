package ru.otus.ai.danilchenko.booking.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record BookingRequest(
        @NotNull @Positive Long petId,
        @NotNull @Positive Long roomId,
        @NotNull @FutureOrPresent LocalDate checkIn,
        @NotNull @FutureOrPresent LocalDate checkOut
) {
}
