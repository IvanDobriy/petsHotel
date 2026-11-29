package ru.otus.ai.danilchenko.wallet;

import java.math.BigDecimal;

public record HotelService(long id, String name, String description, BigDecimal price, String currency,
                           boolean active, boolean bookingRequired) {
}
