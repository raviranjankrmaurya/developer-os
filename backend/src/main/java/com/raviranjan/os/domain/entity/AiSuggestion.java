package com.raviranjan.os.domain.entity;

import com.raviranjan.os.common.BaseEntity;
import com.raviranjan.os.domain.enums.SuggestionStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * A drafted piece of content. It is never applied automatically: the owner accepts it, and only
 * then does the text reach their profile or a project.
 */
@Entity
@Table(name = "ai_suggestions",
        indexes = @Index(name = "ix_suggestions_user", columnList = "user_id,created_at"))
public class AiSuggestion extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    /** Which field this drafts: PROFILE_BIO, PROFILE_HEADLINE, PROJECT_DESCRIPTION, SKILLS. */
    @Column(name = "feature", nullable = false, length = 40)
    private String feature;

    /** The row the text would be applied to, when the feature targets one. */
    @Column(name = "target_id")
    private UUID targetId;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SuggestionStatus status = SuggestionStatus.PENDING;

    @Column(name = "model", length = 100)
    private String model;

    @Column(name = "decided_at")
    private Instant decidedAt;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getFeature() { return feature; }
    public void setFeature(String feature) { this.feature = feature; }

    public UUID getTargetId() { return targetId; }
    public void setTargetId(UUID targetId) { this.targetId = targetId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public SuggestionStatus getStatus() { return status; }
    public void setStatus(SuggestionStatus status) { this.status = status; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
}
