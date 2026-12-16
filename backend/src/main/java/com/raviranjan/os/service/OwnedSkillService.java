package com.raviranjan.os.service;

import com.raviranjan.os.dto.skill.SkillDto;

import java.util.List;
import java.util.UUID;

/** A portfolio owner's own skills. Skill names are unique per owner, not globally. */
public interface OwnedSkillService {

    List<SkillDto> list(UUID ownerId);

    SkillDto create(UUID ownerId, SkillDto request);

    SkillDto update(UUID ownerId, UUID id, SkillDto request);

    void delete(UUID ownerId, UUID id);
}
