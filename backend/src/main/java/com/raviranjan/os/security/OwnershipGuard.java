package com.raviranjan.os.security;

import com.raviranjan.os.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * The single place where "who is the caller" and "may they touch this row" are decided.
 *
 * <p>Ownership is always derived from the authenticated principal — never from a request body,
 * query parameter or path variable.</p>
 */
@Component
public class OwnershipGuard {

    /** The authenticated portfolio owner, or empty when the caller is anonymous or an operator. */
    public Optional<UUID> currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        if (authentication.getPrincipal() instanceof AppUserPrincipal principal) {
            return Optional.of(principal.getId());
        }
        return Optional.empty();
    }

    /** The authenticated portfolio owner; throws 401 when the caller is not one. */
    public UUID requireUserId() {
        return currentUserId().orElseThrow(
                () -> new UnauthorizedException("Authentication as a portfolio owner is required"));
    }

    /**
     * Asserts that the caller owns the row. A missing row and a row owned by somebody else are
     * reported identically (404 by the caller) so the API never reveals that another user's
     * record exists.
     */
    public void assertOwner(UUID ownerId) {
        UUID current = requireUserId();
        if (ownerId == null || !current.equals(ownerId)) {
            throw new ForbiddenOwnershipException();
        }
    }

    /** Thrown when a row belongs to another user. Controllers translate it to 404. */
    public static class ForbiddenOwnershipException extends RuntimeException {
        public ForbiddenOwnershipException() {
            super("Resource not found");
        }
    }
}
