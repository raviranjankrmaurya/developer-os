package com.raviranjan.os.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.raviranjan.os.domain.entity.*;
import com.raviranjan.os.domain.enums.PortfolioStatus;
import com.raviranjan.os.domain.enums.ProjectStatus;
import com.raviranjan.os.dto.portfolio.PortfolioSnapshotDto;
import com.raviranjan.os.dto.portfolio.PublicationStatusDto;
import com.raviranjan.os.dto.portfolio.PublishedProjectDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.exception.ResourceNotFoundException;
import com.raviranjan.os.exception.UnauthorizedException;
import com.raviranjan.os.mapper.CareerMapper;
import com.raviranjan.os.mapper.ProfileMapper;
import com.raviranjan.os.mapper.SkillMapper;
import com.raviranjan.os.repository.*;
import com.raviranjan.os.security.JwtTokenProvider;
import com.raviranjan.os.service.PortfolioPublishingService;
import com.raviranjan.os.service.TemplateService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PortfolioPublishingServiceImpl implements PortfolioPublishingService {

    private static final long PREVIEW_TOKEN_TTL_MS = 30L * 60L * 1000L;

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ProjectRepository projectRepository;
    private final ExperienceRepository experienceRepository;
    private final EducationRepository educationRepository;
    private final SkillRepository skillRepository;
    private final AchievementRepository achievementRepository;
    private final CertificationRepository certificationRepository;
    private final PortfolioRepository portfolioRepository;
    private final PortfolioPublicationRepository publicationRepository;
    private final ProfileMapper profileMapper;
    private final CareerMapper careerMapper;
    private final SkillMapper skillMapper;
    private final JwtTokenProvider tokenProvider;
    private final TemplateService templateService;
    private final ObjectMapper objectMapper;

    public PortfolioPublishingServiceImpl(UserRepository userRepository,
                                          ProfileRepository profileRepository,
                                          ProjectRepository projectRepository,
                                          ExperienceRepository experienceRepository,
                                          EducationRepository educationRepository,
                                          SkillRepository skillRepository,
                                          AchievementRepository achievementRepository,
                                          CertificationRepository certificationRepository,
                                          PortfolioRepository portfolioRepository,
                                          PortfolioPublicationRepository publicationRepository,
                                          ProfileMapper profileMapper,
                                          CareerMapper careerMapper,
                                          SkillMapper skillMapper,
                                          JwtTokenProvider tokenProvider,
                                          TemplateService templateService,
                                          ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.projectRepository = projectRepository;
        this.experienceRepository = experienceRepository;
        this.educationRepository = educationRepository;
        this.skillRepository = skillRepository;
        this.achievementRepository = achievementRepository;
        this.certificationRepository = certificationRepository;
        this.portfolioRepository = portfolioRepository;
        this.publicationRepository = publicationRepository;
        this.profileMapper = profileMapper;
        this.careerMapper = careerMapper;
        this.skillMapper = skillMapper;
        this.tokenProvider = tokenProvider;
        this.templateService = templateService;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------ owner side

    @Override
    @Transactional(readOnly = true)
    public PublicationStatusDto status(UUID ownerId) {
        User owner = requireOwner(ownerId);
        Portfolio portfolio = portfolioRepository.findByUserId(ownerId).orElse(null);
        if (portfolio == null) {
            return new PublicationStatusDto(PortfolioStatus.DRAFT.name(), 0, null,
                    "/u/" + owner.getUsername(), true);
        }
        boolean changed = hasUnpublishedChanges(owner, portfolio);
        return new PublicationStatusDto(portfolio.getStatus().name(), portfolio.getCurrentVersion(),
                portfolio.getPublishedAt(), "/u/" + owner.getUsername(), changed);
    }

    @Override
    @Transactional
    @CacheEvict(value = "public_portfolio", allEntries = true)
    public PortfolioSnapshotDto publish(UUID ownerId) {
        User owner = requireOwner(ownerId);
        Portfolio portfolio = portfolioRepository.findByUserId(ownerId).orElseGet(() -> {
            Portfolio created = new Portfolio();
            created.setUserId(ownerId);
            return created;
        });

        int version = portfolio.getCurrentVersion() + 1;
        PortfolioSnapshotDto snapshot = buildSnapshot(owner, version);

        PortfolioPublication publication = new PortfolioPublication();
        publication.setPortfolioId(portfolio.getId());
        publication.setUserId(ownerId);
        publication.setVersion(version);
        publication.setSnapshot(writeJson(snapshot));
        publication.setPublishedAt(Instant.now());

        portfolio.setCurrentVersion(version);
        portfolio.setStatus(PortfolioStatus.PUBLISHED);
        portfolio.setPublishedAt(publication.getPublishedAt());
        portfolio.setUnpublishedAt(null);
        portfolio = portfolioRepository.save(portfolio);

        publication.setPortfolioId(portfolio.getId());
        publicationRepository.save(publication);
        return snapshot;
    }

    @Override
    @Transactional
    @CacheEvict(value = "public_portfolio", allEntries = true)
    public void unpublish(UUID ownerId) {
        Portfolio portfolio = portfolioRepository.findByUserId(ownerId)
                .orElseThrow(() -> new BadRequestException("This portfolio has never been published"));
        portfolio.setStatus(PortfolioStatus.UNPUBLISHED);
        portfolio.setUnpublishedAt(Instant.now());
        portfolioRepository.save(portfolio);
    }

    @Override
    @Transactional(readOnly = true)
    public PortfolioSnapshotDto draftSnapshot(UUID ownerId) {
        return buildSnapshot(requireOwner(ownerId), currentVersion(ownerId));
    }

    @Override
    @Transactional(readOnly = true)
    public String createPreviewToken(UUID ownerId) {
        requireOwner(ownerId);
        return tokenProvider.generatePreviewToken(ownerId, PREVIEW_TOKEN_TTL_MS);
    }

    // ------------------------------------------------------------------ public side

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "public_portfolio", key = "#username.toLowerCase()")
    public PortfolioSnapshotDto publishedSnapshot(String username) {
        User owner = userRepository.findByUsernameIgnoreCaseAndDeletedAtIsNull(normalise(username))
                .orElseThrow(() -> notFound());
        Portfolio portfolio = portfolioRepository.findByUserId(owner.getId())
                .filter(p -> p.getStatus() == PortfolioStatus.PUBLISHED)
                .orElseThrow(() -> notFound());

        PortfolioPublication publication = publicationRepository
                .findFirstByPortfolioIdOrderByVersionDesc(portfolio.getId())
                .orElseThrow(() -> notFound());
        return readJson(publication.getSnapshot());
    }

    @Override
    @Transactional(readOnly = true)
    public PortfolioSnapshotDto previewSnapshot(String username, String previewToken) {
        if (previewToken == null || previewToken.isBlank()) {
            throw new UnauthorizedException("A preview token is required");
        }
        UUID tokenOwner;
        try {
            tokenOwner = tokenProvider.parsePreviewToken(previewToken);
        } catch (Exception e) {
            throw new UnauthorizedException("This preview link has expired. Generate a new one.");
        }
        User owner = userRepository.findByUsernameIgnoreCaseAndDeletedAtIsNull(normalise(username))
                .orElseThrow(() -> notFound());
        // A preview token is only good for its own owner's draft.
        if (!owner.getId().equals(tokenOwner)) {
            throw new UnauthorizedException("This preview link does not belong to that portfolio");
        }
        return buildSnapshot(owner, currentVersion(owner.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> publishedUsernames() {
        return portfolioRepository.findByStatus(PortfolioStatus.PUBLISHED).stream()
                .map(p -> userRepository.findByIdAndDeletedAtIsNull(p.getUserId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .map(User::getUsername)
                .sorted()
                .toList();
    }

    // ------------------------------------------------------------------ internals

    private PortfolioSnapshotDto buildSnapshot(User owner, int version) {
        PortfolioSnapshotDto snapshot = new PortfolioSnapshotDto();
        snapshot.setUsername(owner.getUsername());
        snapshot.setDisplayName(owner.getDisplayName());
        snapshot.setVersion(version);
        snapshot.setGeneratedAt(Instant.now());
        snapshot.setTemplateSlug(templateService.currentSlug(owner.getId()));

        profileRepository.findByUserId(owner.getId()).ifPresent(profile -> {
            snapshot.setFullName(profile.getFullName());
            snapshot.setHeadline(profile.getHeadline());
            snapshot.setBio(profile.getBio());
            snapshot.setAvatarUrl(profile.getAvatarUrl());
            snapshot.setLocation(profile.getLocation());
            snapshot.setContactEmail(profile.getEmail());
            snapshot.setResumeUrl(profile.getResumeUrl());
            snapshot.setCurrentFocus(profile.getCurrentFocus());
            snapshot.setAvailableForHire(profile.isAvailableForHire());
            snapshot.setSocialLinks(profile.getSocialLinks() == null ? List.of()
                    : profile.getSocialLinks().stream()
                        .filter(SocialLink::isVisible)
                        .map(profileMapper::toSocialLinkDto)
                        .toList());
        });
        if (snapshot.getSocialLinks() == null) {
            snapshot.setSocialLinks(List.of());
        }

        snapshot.setProjects(projectRepository
                .findByUserIdAndStatusAndDeletedAtIsNullOrderByDisplayOrderAsc(owner.getId(), ProjectStatus.PUBLISHED)
                .stream().map(PublishedProjectDto::from).toList());
        snapshot.setExperiences(experienceRepository
                .findByUserIdOrderByStartDateDesc(owner.getId()).stream().map(careerMapper::toDto).toList());
        snapshot.setEducation(educationRepository
                .findByUserIdOrderByDisplayOrderAsc(owner.getId()).stream().map(careerMapper::toDto).toList());
        snapshot.setSkills(skillRepository
                .findByUserIdOrderByDisplayOrderAsc(owner.getId()).stream().map(skillMapper::toDto).toList());
        snapshot.setAchievements(achievementRepository
                .findByUserIdOrderByDisplayOrderAsc(owner.getId()).stream().map(careerMapper::toDto).toList());
        snapshot.setCertifications(certificationRepository
                .findByUserIdOrderByDisplayOrderAsc(owner.getId()).stream().map(careerMapper::toDto).toList());
        return snapshot;
    }

    /**
     * True when the draft differs from what is published. The comparison ignores the fields that
     * change on every build (timestamp and version), otherwise it would always report a change.
     */
    private boolean hasUnpublishedChanges(User owner, Portfolio portfolio) {
        if (portfolio.getCurrentVersion() == 0) {
            return true;
        }
        return publicationRepository.findFirstByPortfolioIdOrderByVersionDesc(portfolio.getId())
                .map(publication -> {
                    try {
                        PortfolioSnapshotDto stored = readJson(publication.getSnapshot());
                        PortfolioSnapshotDto current = buildSnapshot(owner, portfolio.getCurrentVersion());
                        stored.setGeneratedAt(null);
                        current.setGeneratedAt(null);
                        return !writeJson(stored).equals(writeJson(current));
                    } catch (Exception e) {
                        return true;
                    }
                })
                .orElse(true);
    }

    private int currentVersion(UUID ownerId) {
        return portfolioRepository.findByUserId(ownerId).map(Portfolio::getCurrentVersion).orElse(0);
    }

    private User requireOwner(UUID ownerId) {
        return userRepository.findByIdAndDeletedAtIsNull(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", ownerId));
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("Could not serialise the portfolio snapshot", e);
        }
    }

    private PortfolioSnapshotDto readJson(String json) {
        try {
            return objectMapper.readValue(json, PortfolioSnapshotDto.class);
        } catch (Exception e) {
            throw new IllegalStateException("Could not read the stored portfolio snapshot", e);
        }
    }

    private String normalise(String username) {
        return username == null ? "" : username.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Portfolio", "username", "not published");
    }
}
