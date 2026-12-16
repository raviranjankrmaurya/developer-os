package com.raviranjan.os.service;

import com.raviranjan.os.dto.ai.AiUsageDto;
import com.raviranjan.os.dto.ai.SuggestionDto;

import java.util.List;
import java.util.UUID;

/**
 * Owner-facing AI: drafts content, and applies it only when the owner accepts.
 * Every method is scoped by owner id.
 */
public interface AiStudioService {

    SuggestionDto draft(UUID ownerId, String feature, UUID targetId);

    List<SuggestionDto> list(UUID ownerId);

    /** Applies the draft to its target and marks it accepted. */
    SuggestionDto accept(UUID ownerId, UUID suggestionId);

    SuggestionDto discard(UUID ownerId, UUID suggestionId);

    AiUsageDto usage(UUID ownerId);
}
