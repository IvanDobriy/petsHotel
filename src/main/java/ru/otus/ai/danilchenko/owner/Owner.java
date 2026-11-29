package ru.otus.ai.danilchenko.owner;

import java.time.Instant;

public record Owner(long id, String name, String phone, String email, Instant createdAt, Instant updatedAt) {
}
