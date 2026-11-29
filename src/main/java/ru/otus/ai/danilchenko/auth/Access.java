package ru.otus.ai.danilchenko.auth;

import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

public final class Access {
    private Access() {
    }

    public static Actor actor() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof Actor actor) {
            return actor;
        }
        throw new AccessDeniedException("Authentication required");
    }

    public static Actor actorOrSystem() {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            return Actor.system();
        }
        return actor();
    }

    public static Actor owner(long ownerId) {
        var actor = actor();
        if (actor.role() != Actor.Role.OWNER || !Objects.equals(actor.ownerId(), ownerId)) {
            throw new AccessDeniedException("Owner access required");
        }
        return actor;
    }

    public static void ownerOrStaff(Long ownerId) {
        var actor = actor();
        if (actor.role() != Actor.Role.STAFF && (ownerId == null || !ownerId.equals(actor.ownerId()))) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public static Actor staff() {
        var actor = actor();
        if (actor.role() != Actor.Role.STAFF) {
            throw new AccessDeniedException("Staff access required");
        }
        return actor;
    }
}
