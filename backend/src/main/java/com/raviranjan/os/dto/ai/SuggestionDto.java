package com.raviranjan.os.dto.ai;

import com.raviranjan.os.domain.entity.AiSuggestion;

import java.time.Instant;
import java.util.UUID;

public class SuggestionDto {

    private final UUID id;
    private final String feature;
    private final UUID targetId;
    private final String content;
    private final String status;
    private final String model;
    private final Instant createdAt;
    private final Instant decidedAt;

    public SuggestionDto(AiSuggestion suggestion) {
        this.id = suggestion.getId();
        this.feature = suggestion.getFeature();
        this.targetId = suggestion.getTargetId();
        this.content = suggestion.getContent();
        this.status = suggestion.getStatus().name();
        this.model = suggestion.getModel();
        this.createdAt = suggestion.getCreatedAt();
        this.decidedAt = suggestion.getDecidedAt();
    }

    public UUID getId() { return id; }
    public String getFeature() { return feature; }
    public UUID getTargetId() { return targetId; }
    public String getContent() { return content; }
    public String getStatus() { return status; }
    public String getModel() { return model; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDecidedAt() { return decidedAt; }
}
