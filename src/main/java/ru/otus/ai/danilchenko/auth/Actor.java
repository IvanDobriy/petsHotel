package ru.otus.ai.danilchenko.auth;

public record Actor(Role role, String id, Long ownerId) {
    public enum Role { OWNER, STAFF, SYSTEM }

    public static Actor system() {
        return new Actor(Role.SYSTEM, "system", null);
    }
}
