package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.LabExperiment;
import com.raviranjan.os.dto.lab.LabExperimentDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.domain.enums.LabStatus;
import com.raviranjan.os.mapper.LabExperimentMapper;
import com.raviranjan.os.repository.LabExperimentRepository;
import com.raviranjan.os.service.OwnedLabService;
import com.raviranjan.os.service.OwnedContentSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OwnedLabServiceImpl implements OwnedLabService {

    private final LabExperimentRepository repository;
    private final LabExperimentMapper mapper;
    private final OwnedContentSupport support;

    public OwnedLabServiceImpl(LabExperimentRepository repository, LabExperimentMapper mapper, OwnedContentSupport support) {
        this.repository = repository;
        this.mapper = mapper;
        this.support = support;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LabExperimentDto> list(UUID ownerId) {
        return repository.findByUserIdOrderByCreatedAtDesc(ownerId).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public LabExperimentDto create(UUID ownerId, LabExperimentDto request) {
        LabExperiment entity = new LabExperiment();
        entity.setUser(support.requireOwner(ownerId));
        entity.setSlug(uniqueSlug(request.getSlug(), request.getTitle(), repository::existsBySlug));
        apply(entity, request);
        LabExperiment saved = repository.save(entity);
        return mapper.toDto(saved);
    }

    @Override
    @Transactional
    public LabExperimentDto update(UUID ownerId, UUID id, LabExperimentDto request) {
        LabExperiment entity = repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("LabExperiment", id));
        if (request.getSlug() != null && !request.getSlug().isBlank()
                && !request.getSlug().trim().equals(entity.getSlug())) {
            entity.setSlug(uniqueSlug(request.getSlug(), request.getTitle(), repository::existsBySlug));
        }
        apply(entity, request);
        LabExperiment saved = repository.save(entity);
        return mapper.toDto(saved);
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("LabExperiment", id)));
    }

    private void apply(LabExperiment entity, LabExperimentDto dto) {
        if (dto == null) {
            throw new BadRequestException("Request body is required");
        }
        if (support.isBlank(dto.getTitle()) || support.isBlank(dto.getObjective())
                || support.isBlank(dto.getDescription())) {
            throw new BadRequestException("Title, objective and description are required");
        }
        entity.setTitle(dto.getTitle().trim());
        entity.setObjective(dto.getObjective());
        entity.setDescription(dto.getDescription());
        entity.setTechnologies(dto.getTechnologies());
        entity.setResults(dto.getResults());
        entity.setGithubUrl(dto.getGithubUrl());
        entity.setProgress(Math.max(0, Math.min(100, dto.getProgress())));
        entity.setStatus(parseEnum(LabStatus.class, dto.getStatus() == null ? null : dto.getStatus().name(),
                LabStatus.ACTIVE));
    }

    private <E extends Enum<E>> E parseEnum(Class<E> type, String value, E fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown status: " + value);
        }
    }

    private String uniqueSlug(String requested, String title, java.util.function.Predicate<String> exists) {
        String base = requested != null && !requested.isBlank() ? requested.trim() : title;
        String slug = base == null ? "" : base.toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (slug.isBlank()) {
            slug = "item";
        }
        if (!exists.test(slug)) {
            return slug;
        }
        // Two owners may pick the same title; the slug stays unique by adding a short suffix.
        for (int i = 0; i < 5; i++) {
            String candidate = slug + "-" + java.util.UUID.randomUUID().toString().substring(0, 6);
            if (!exists.test(candidate)) {
                return candidate;
            }
        }
        throw new BadRequestException("Could not build a unique slug; choose one yourself");
    }
}
