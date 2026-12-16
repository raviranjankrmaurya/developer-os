package com.raviranjan.os.dto.user;

import com.raviranjan.os.domain.entity.User;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Public-safe representation of a user account: no password hash, no lockout internals. */
public class UserSummary {

    private final UUID id;
    private final String email;
    private final String username;
    private final String displayName;
    private final String status;
    private final boolean emailVerified;
    private final List<String> roles;
    private final Instant createdAt;

    public UserSummary(UUID id, String email, String username, String displayName, String status,
                       boolean emailVerified, List<String> roles, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.username = username;
        this.displayName = displayName;
        this.status = status;
        this.emailVerified = emailVerified;
        this.roles = roles;
        this.createdAt = createdAt;
    }

    public static UserSummary from(User user) {
        List<String> roles = user.getRoles() == null ? List.of()
                : user.getRoles().stream()
                    .filter(r -> r != null && r.getName() != null)
                    .map(r -> r.getName())
                    .sorted()
                    .toList();
        return new UserSummary(user.getId(), user.getEmail(), user.getUsername(), user.getDisplayName(),
                user.getStatus() == null ? null : user.getStatus().name(),
                user.getEmailVerifiedAt() != null, roles, user.getCreatedAt());
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getStatus() { return status; }
    public boolean isEmailVerified() { return emailVerified; }
    public List<String> getRoles() { return roles; }
    public Instant getCreatedAt() { return createdAt; }
}
