package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.Article;
import com.raviranjan.os.dto.writing.OwnedArticleDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.domain.enums.ArticleStatus;
import com.raviranjan.os.domain.enums.ArticleStatus;
import com.raviranjan.os.repository.ArticleRepository;
import com.raviranjan.os.service.OwnedArticleService;
import com.raviranjan.os.service.OwnedContentSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OwnedArticleServiceImpl implements OwnedArticleService {

    private final ArticleRepository repository;
    private final OwnedContentSupport support;

    public OwnedArticleServiceImpl(ArticleRepository repository, OwnedContentSupport support) {
        this.repository = repository;
        this.support = support;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OwnedArticleDto> list(UUID ownerId) {
        return repository.findByUserIdOrderByCreatedAtDesc(ownerId).stream()
                .map(OwnedArticleDto::from)
                .toList();
    }

    @Override
    @Transactional
    public OwnedArticleDto create(UUID ownerId, OwnedArticleDto request) {
        Article entity = new Article();
        entity.setUser(support.requireOwner(ownerId));
        entity.setSlug(uniqueSlug(request.getSlug(), request.getTitle(), repository::existsBySlug));
        apply(entity, request);
        Article saved = repository.save(entity);
        return OwnedArticleDto.from(saved);
    }

    @Override
    @Transactional
    public OwnedArticleDto update(UUID ownerId, UUID id, OwnedArticleDto request) {
        Article entity = repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Article", id));
        if (request.getSlug() != null && !request.getSlug().isBlank()
                && !request.getSlug().trim().equals(entity.getSlug())) {
            entity.setSlug(uniqueSlug(request.getSlug(), request.getTitle(), repository::existsBySlug));
        }
        apply(entity, request);
        Article saved = repository.save(entity);
        return OwnedArticleDto.from(saved);
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(repository.findByIdAndUserId(id, ownerId)
                .orElseThrow(() -> support.notFound("Article", id)));
    }

    private void apply(Article entity, OwnedArticleDto dto) {
        if (dto == null) {
            throw new BadRequestException("Request body is required");
        }
        if (support.isBlank(dto.getTitle()) || support.isBlank(dto.getContent())) {
            throw new BadRequestException("Title and content are required");
        }
        entity.setTitle(dto.getTitle().trim());
        entity.setSummary(dto.getSummary());
        entity.setContent(dto.getContent());
        entity.setCoverImageUrl(dto.getCoverImageUrl());
        entity.setSeoTitle(dto.getSeoTitle());
        entity.setSeoDescription(dto.getSeoDescription());
        entity.setReadingTimeMinutes(Math.max(1, dto.getReadingTimeMinutes()));
        entity.setStatus(parseEnum(ArticleStatus.class, dto.getStatus(), ArticleStatus.DRAFT));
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
