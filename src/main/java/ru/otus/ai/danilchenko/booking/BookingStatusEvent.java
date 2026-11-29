package ru.otus.ai.danilchenko.booking;

import java.time.Instant;
import ru.otus.ai.danilchenko.auth.Actor;

public record BookingStatusEvent(long id, long bookingId, BookingStatus previousStatus, BookingStatus newStatus,
                                 Actor.Role actorRole, String actorId, String reason, Instant createdAt) {
}
