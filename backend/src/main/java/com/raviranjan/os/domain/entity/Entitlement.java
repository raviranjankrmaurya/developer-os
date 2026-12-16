package com.raviranjan.os.domain.entity;

import com.raviranjan.os.common.BaseEntity;
import com.raviranjan.os.domain.enums.EntitlementSource;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Access to a paid template.
 *
 * <p>{@code expiresAt == null} means permanent, which is what a one-time purchase grants. A
 * subscription entitlement always carries the subscription's period end, so expiry revokes access
 * without touching the user's content.</p>
 */
@Entity
@Table(name = "entitlements",
        indexes = {
                @Index(name = "ix_ent_user", columnList = "user_id"),
                @Index(name = "ix_ent_user_template", columnList = "user_id,template_id")
        })
public class Entitlement extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "template_id", nullable = false)
    private UUID templateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private EntitlementSource source;

    @Column(name = "expires_at")
    private Instant expiresAt;

    public boolean isActiveAt(Instant moment) {
        return expiresAt == null || expiresAt.isAfter(moment);
    }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public UUID getTemplateId() { return templateId; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }

    public EntitlementSource getSource() { return source; }
    public void setSource(EntitlementSource source) { this.source = source; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
}
