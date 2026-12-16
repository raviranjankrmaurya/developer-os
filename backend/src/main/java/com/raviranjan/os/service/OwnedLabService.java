package com.raviranjan.os.service;

import com.raviranjan.os.dto.lab.LabExperimentDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own experiments. Every method is scoped by owner id. */
public interface OwnedLabService {

    List<LabExperimentDto> list(UUID ownerId);

    LabExperimentDto create(UUID ownerId, LabExperimentDto request);

    LabExperimentDto update(UUID ownerId, UUID id, LabExperimentDto request);

    void delete(UUID ownerId, UUID id);
}
