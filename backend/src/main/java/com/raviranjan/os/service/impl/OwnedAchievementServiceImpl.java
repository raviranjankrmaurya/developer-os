package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.Achievement;
import com.raviranjan.os.dto.career.AchievementDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.mapper.CareerMapper;
import com.raviranjan.os.repository.AchievementRepository;
import com.raviranjan.os.service.OwnedAchievementService;
import com.raviranjan.os.service.OwnedContentSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class OwnedAchievementServiceImpl implements OwnedAchievementService {

    private final AchievementRepository repository;
    private final CareerMapper mapper;
    private final OwnedContentSupport support;

    public OwnedAchievementServiceImpl(AchievementRepository repository, CareerMapper mapper, OwnedContentSupport support) {
        this.repository = repository;
        this.mapper = mapper;
        this.support = support;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AchievementDto> list(UUID ownerId) {
        return repository.findByUserIdOrderByDisplayOrderAsc(ownerId).stream().map(mapper::toDto).toList();
    }

    @Override
    @Transactional
    public AchievementDto create(UUID ownerId, AchievementDto request) {
        Achievement entity = new Achievement();
        entity.setUser(support.requireOwner(ownerId));
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public AchievementDto update(UUID ownerId, UUID id, AchievementDto request) {
        Achievement entity = repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Achievement", id));
        apply(entity, request);
        return mapper.toDto(repository.save(entity));
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Achievement", id)));
    }

    private void apply(Achievement entity, AchievementDto dto) {
        if (dto == null || support.isBlank(dto.getTitle()) || support.isBlank(dto.getOrganization())) {
            throw new BadRequestException("Title and issuer are required");
        }
        entity.setTitle(dto.getTitle().trim());
        entity.setCategory(dto.getCategory());
        entity.setOrganization(dto.getOrganization().trim());
        entity.setDate(dto.getDate() != null ? dto.getDate() : LocalDate.now());
        entity.setDescription(dto.getDescription());
        entity.setProofUrl(dto.getProofUrl());
        entity.setCertificate(dto.getCertificate());
        entity.setFeatured(dto.isFeatured());
        entity.setDisplayOrder(dto.getDisplayOrder());
    }
}
