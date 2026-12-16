package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.Research;
import com.raviranjan.os.dto.research.ResearchDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.domain.enums.ResearchStatus;
import com.raviranjan.os.mapper.ResearchMapper;
import com.raviranjan.os.repository.ResearchRepository;
import com.raviranjan.os.service.OwnedResearchService;
import com.raviranjan.os.service.OwnedContentSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OwnedResearchServiceImpl implements OwnedResearchService {

    private final ResearchRepository repository;
    private final ResearchMapper mapper;
    private final OwnedContentSupport support;

    public OwnedResearchServiceImpl(ResearchRepository repository, ResearchMapper mapper, OwnedContentSupport support) {
        this.repository = repository;
        this.mapper = mapper;
        this.support = support;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResearchDto> list(UUID ownerId) {
        return repository.findByUserIdOrderByCreatedAtDesc(ownerId).stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public ResearchDto create(UUID ownerId, ResearchDto request) {
        Research entity = new Research();
        entity.setUser(support.requireOwner(ownerId));
        entity.setSlug(uniqueSlug(request.getSlug(), request.getTitle(), repository::existsBySlug));
        apply(entity, request);
        Research saved = repository.save(entity);
        return mapper.toDto(saved);
    }

    @Override
    @Transactional
    public ResearchDto update(UUID ownerId, UUID id, ResearchDto request) {
        Research entity = repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Research", id));
        if (request.getSlug() != null && !request.getSlug().isBlank()
                && !request.getSlug().trim().equals(entity.getSlug())) {
            entity.setSlug(uniqueSlug(request.getSlug(), request.getTitle(), repository::existsBySlug));
        }
        apply(entity, request);
        Research saved = repository.save(entity);
        return mapper.toDto(saved);
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Research", id)));
    }

    private void apply(Research entity, ResearchDto dto) {
        if (dto == null) {
            throw new BadRequestException("Request body is required");
        }
        if (support.isBlank(dto.getTitle()) || support.isBlank(dto.getAbstractText())
                || support.isBlank(dto.getAuthors())) {
            throw new BadRequestException("Title, abstract and authors are required");
        }
        entity.setTitle(dto.getTitle().trim());
        entity.setAbstractText(dto.getAbstractText());
        entity.setAuthors(dto.getAuthors().trim());
        entity.setPublication(dto.getPublication());
        entity.setDoi(dto.getDoi());
        entity.setPdfUrl(dto.getPdfUrl());
        entity.setGithubUrl(dto.getGithubUrl());
        entity.setStatus(parseEnum(ResearchStatus.class, dto.getStatus() == null ? null : dto.getStatus().name(),
                ResearchStatus.IN_PROGRESS));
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
