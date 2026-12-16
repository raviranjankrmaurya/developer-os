package com.raviranjan.os.service;

import com.raviranjan.os.dto.career.EducationDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own education. Every method is scoped by owner id. */
public interface OwnedEducationService {

    List<EducationDto> list(UUID ownerId);

    EducationDto create(UUID ownerId, EducationDto request);

    EducationDto update(UUID ownerId, UUID id, EducationDto request);

    void delete(UUID ownerId, UUID id);
}
