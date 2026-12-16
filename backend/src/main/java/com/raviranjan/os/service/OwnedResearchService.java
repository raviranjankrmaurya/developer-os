package com.raviranjan.os.service;

import com.raviranjan.os.dto.research.ResearchDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own papers. Every method is scoped by owner id. */
public interface OwnedResearchService {

    List<ResearchDto> list(UUID ownerId);

    ResearchDto create(UUID ownerId, ResearchDto request);

    ResearchDto update(UUID ownerId, UUID id, ResearchDto request);

    void delete(UUID ownerId, UUID id);
}
