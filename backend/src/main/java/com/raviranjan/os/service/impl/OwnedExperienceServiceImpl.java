package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.Experience;
import com.raviranjan.os.dto.career.ExperienceDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.mapper.CareerMapper;
import com.raviranjan.os.repository.ExperienceRepository;
import com.raviranjan.os.service.OwnedExperienceService;
import com.raviranjan.os.service.OwnedContentSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class OwnedExperienceServiceImpl implements OwnedExperienceService {

    private final ExperienceRepository repository;
    private final CareerMapper mapper;
    private final OwnedContentSupport support;

    public OwnedExperienceServiceImpl(ExperienceRepository repository, CareerMapper mapper, OwnedContentSupport support) {
        this.repository = repository;
        this.mapper = mapper;
        this.support = support;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExperienceDto> list(UUID ownerId) {
        return repository.findByUserIdOrderByStartDateDesc(ownerId).stream().map(mapper::toDto).toList();
    }

    @Override
    @Transactional
    public ExperienceDto create(UUID ownerId, ExperienceDto request) {
        Experience entity = new Experience();
        entity.setUser(support.requireOwner(ownerId));
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public ExperienceDto update(UUID ownerId, UUID id, ExperienceDto request) {
        Experience entity = repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Experience", id));
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Experience", id)));
    }

    private void apply(Experience entity, ExperienceDto dto) {
        if (dto == null || support.isBlank(dto.getCompany()) || support.isBlank(dto.getRole())) {
            throw new BadRequestException("Company and role are required");
        }
        entity.setCompany(dto.getCompany().trim());
        entity.setRole(dto.getRole().trim());
        if (!support.isBlank(dto.getEmploymentType())) {
            entity.setEmploymentType(dto.getEmploymentType().trim());
        }
        entity.setLocation(dto.getLocation());
        entity.setStartDate(dto.getStartDate() != null ? dto.getStartDate() : LocalDate.now());
        entity.setEndDate(dto.getEndDate());
        entity.setCurrent(dto.isCurrent());
        entity.setDescription(dto.getDescription());
        entity.setResponsibilities(dto.getResponsibilities());
        entity.setTechnologies(dto.getTechnologies());
        entity.setAchievements(dto.getAchievements());
        entity.setOfferLetterUrl(dto.getOfferLetterUrl());
        entity.setCertificateUrl(dto.getCertificateUrl());
        entity.setDisplayOrder(dto.getDisplayOrder());
    }
}
