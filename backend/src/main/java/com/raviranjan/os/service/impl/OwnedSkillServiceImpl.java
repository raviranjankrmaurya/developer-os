package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.Skill;
import com.raviranjan.os.domain.entity.SkillCategory;
import com.raviranjan.os.dto.skill.SkillDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.mapper.SkillMapper;
import com.raviranjan.os.repository.SkillCategoryRepository;
import com.raviranjan.os.repository.SkillRepository;
import com.raviranjan.os.service.OwnedContentSupport;
import com.raviranjan.os.service.OwnedSkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class OwnedSkillServiceImpl implements OwnedSkillService {

    private final SkillRepository repository;
    private final SkillCategoryRepository categoryRepository;
    private final SkillMapper mapper;
    private final OwnedContentSupport support;

    public OwnedSkillServiceImpl(SkillRepository repository, SkillCategoryRepository categoryRepository,
                                 SkillMapper mapper, OwnedContentSupport support) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
        this.support = support;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SkillDto> list(UUID ownerId) {
        return repository.findByUserIdOrderByDisplayOrderAsc(ownerId).stream().map(mapper::toDto).toList();
    }

    @Override
    @Transactional
    public SkillDto create(UUID ownerId, SkillDto request) {
        if (request == null || support.isBlank(request.getName())) {
            throw new BadRequestException("Skill name is required");
        }
        repository.findByUserIdAndNameIgnoreCase(ownerId, request.getName().trim())
                .ifPresent(existing -> {
                    throw new BadRequestException("You already have a skill called " + existing.getName());
                });
        Skill entity = new Skill();
        entity.setUser(support.requireOwner(ownerId));
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public SkillDto update(UUID ownerId, UUID id, SkillDto request) {
        Skill entity = repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Skill", id));
        if (request != null && !support.isBlank(request.getName())) {
            repository.findByUserIdAndNameIgnoreCase(ownerId, request.getName().trim())
                    .filter(other -> !other.getId().equals(id))
                    .ifPresent(other -> {
                        throw new BadRequestException("You already have a skill called " + other.getName());
                    });
        }
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Skill", id)));
    }

    private void apply(Skill entity, SkillDto dto) {
        if (dto == null || support.isBlank(dto.getName())) {
            throw new BadRequestException("Skill name is required");
        }
        entity.setName(dto.getName().trim());
        entity.setDescription(dto.getDescription());
        entity.setIcon(dto.getIcon());
        entity.setProficiency(Math.max(0, Math.min(100, dto.getProficiency())));
        entity.setFeatured(dto.isFeatured());
        entity.setDisplayOrder(dto.getDisplayOrder());
        entity.setYearsExperience(dto.getYearsExperience() != null ? dto.getYearsExperience() : BigDecimal.ZERO);
        if (dto.getCategoryId() != null) {
            SkillCategory category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> support.notFound("SkillCategory", dto.getCategoryId()));
            entity.setCategory(category);
        } else if (entity.getCategory() == null) {
            // A skill must belong to a category, and categories are curated platform-wide, so fall
            // back to a shared default rather than rejecting an otherwise valid skill.
            entity.setCategory(defaultCategory());
        }
    }

    private SkillCategory defaultCategory() {
        return categoryRepository.findBySlug("general").orElseGet(() -> {
            SkillCategory category = new SkillCategory();
            category.setName("General");
            category.setSlug("general");
            category.setDescription("Skills without a more specific category");
            category.setDisplayOrder(999);
            return categoryRepository.save(category);
        });
    }
}
