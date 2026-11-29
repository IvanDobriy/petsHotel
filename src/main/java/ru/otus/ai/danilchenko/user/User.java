package ru.otus.ai.danilchenko.user;

import java.time.Instant;

public record User(Long id, String email, String name, Instant createdAt, Instant updatedAt) {
}
