package com.raviranjan.os.service;

import com.raviranjan.os.dto.career.ExperienceDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own experience. Every method is scoped by owner id. */
public interface OwnedExperienceService {

    List<ExperienceDto> list(UUID ownerId);

    ExperienceDto create(UUID ownerId, ExperienceDto request);

    ExperienceDto update(UUID ownerId, UUID id, ExperienceDto request);

    void delete(UUID ownerId, UUID id);
}
