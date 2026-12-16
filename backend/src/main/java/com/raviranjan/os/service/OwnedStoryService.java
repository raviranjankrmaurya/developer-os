package com.raviranjan.os.service;

import com.raviranjan.os.dto.story.ContributionStoryDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own storys. Every method is scoped by owner id. */
public interface OwnedStoryService {

    List<ContributionStoryDto> list(UUID ownerId);

    ContributionStoryDto create(UUID ownerId, ContributionStoryDto request);

    ContributionStoryDto update(UUID ownerId, UUID id, ContributionStoryDto request);

    void delete(UUID ownerId, UUID id);
}
