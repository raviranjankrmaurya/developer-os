package com.raviranjan.os.service;

import com.raviranjan.os.dto.career.AchievementDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own achievements. Every method is scoped by owner id. */
public interface OwnedAchievementService {

    List<AchievementDto> list(UUID ownerId);

    AchievementDto create(UUID ownerId, AchievementDto request);

    AchievementDto update(UUID ownerId, UUID id, AchievementDto request);

    void delete(UUID ownerId, UUID id);
}
