package com.raviranjan.os.service.impl;

import com.raviranjan.os.ai.AiTextGenerator;
import com.raviranjan.os.domain.entity.*;
import com.raviranjan.os.domain.enums.SuggestionStatus;
import com.raviranjan.os.dto.ai.AiUsageDto;
import com.raviranjan.os.dto.ai.SuggestionDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.exception.RateLimitExceededException;
import com.raviranjan.os.exception.ResourceNotFoundException;
import com.raviranjan.os.repository.*;
import com.raviranjan.os.service.AiStudioService;
import com.raviranjan.os.service.OwnedContentSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AiStudioServiceImpl implements AiStudioService {

    private static final Logger log = LoggerFactory.getLogger(AiStudioServiceImpl.class);

    /** Features that map to a real field, so accepting a draft has somewhere to write. */
    private static final List<String> SUPPORTED = List.of(
            "PROFILE_BIO", "PROFILE_HEADLINE", "PROJECT_DESCRIPTION");

    private final AiSuggestionRepository suggestionRepository;
    private final AiUsageEventRepository usageRepository;
    private final ProfileRepository profileRepository;
    private final ProjectRepository projectRepository;
    private final AiTextGenerator generator;
    private final OwnedContentSupport support;

    @Value("${app.ai.daily-limit:20}")
    private int dailyLimit;

    @Value("${app.ai.cost-micros-per-1k-chars:0}")
    private long costMicrosPerThousandChars;

    public AiStudioServiceImpl(AiSuggestionRepository suggestionRepository,
                               AiUsageEventRepository usageRepository,
                               ProfileRepository profileRepository,
                               ProjectRepository projectRepository,
                               AiTextGenerator generator,
                               OwnedContentSupport support) {
        this.suggestionRepository = suggestionRepository;
        this.usageRepository = usageRepository;
        this.profileRepository = profileRepository;
        this.projectRepository = projectRepository;
        this.generator = generator;
        this.support = support;
    }

    @Override
    @Transactional
    public SuggestionDto draft(UUID ownerId, String feature, UUID targetId) {
        String requested = feature == null ? "" : feature.trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED.contains(requested)) {
            throw new BadRequestException("Unknown AI feature: " + feature
                    + ". Supported: " + String.join(", ", SUPPORTED));
        }
        if (!generator.isConfigured()) {
            throw new BadRequestException("AI is not configured on this server. Set GEMINI_API_KEY.");
        }
        enforceQuota(ownerId);

        User owner = support.requireOwner(ownerId);
        String context = buildContext(ownerId, requested, targetId);
        String instruction = instructionFor(requested);

        AiTextGenerator.Draft draft = generator.generate(instruction, context, 400);

        AiSuggestion suggestion = new AiSuggestion();
        suggestion.setUserId(ownerId);
        suggestion.setFeature(requested);
        suggestion.setTargetId(targetId);
        suggestion.setContent(draft.text());
        suggestion.setModel(draft.model());
        suggestion.setStatus(SuggestionStatus.PENDING);
        AiSuggestion saved = suggestionRepository.save(suggestion);

        recordUsage(ownerId, requested, draft);
        log.info("[ai] drafted {} for user {} ({} chars)", requested, owner.getUsername(), draft.text().length());
        return new SuggestionDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SuggestionDto> list(UUID ownerId) {
        return suggestionRepository.findByUserIdOrderByCreatedAtDesc(ownerId).stream()
                .map(SuggestionDto::new)
                .toList();
    }

    @Override
    @Transactional
    public SuggestionDto accept(UUID ownerId, UUID suggestionId) {
        AiSuggestion suggestion = suggestionRepository.findByIdAndUserId(suggestionId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion", "id", suggestionId));
        if (suggestion.getStatus() != SuggestionStatus.PENDING) {
            throw new BadRequestException("This suggestion has already been decided");
        }

        switch (suggestion.getFeature()) {
            case "PROFILE_BIO" -> {
                Profile profile = profileRepository.findByUserId(ownerId)
                        .orElseThrow(() -> new BadRequestException("Fill in your profile before using AI on it"));
                profile.setBio(suggestion.getContent());
                profileRepository.save(profile);
            }
            case "PROFILE_HEADLINE" -> {
                Profile profile = profileRepository.findByUserId(ownerId)
                        .orElseThrow(() -> new BadRequestException("Fill in your profile before using AI on it"));
                profile.setHeadline(suggestion.getContent());
                profileRepository.save(profile);
            }
            case "PROJECT_DESCRIPTION" -> {
                Project project = projectRepository
                        .findByIdAndUserIdAndDeletedAtIsNull(suggestion.getTargetId(), ownerId)
                        .orElseThrow(() -> new ResourceNotFoundException("Project", "id", suggestion.getTargetId()));
                project.setFullDescription(suggestion.getContent());
                projectRepository.save(project);
            }
            default -> throw new BadRequestException("This suggestion cannot be applied automatically");
        }

        suggestion.setStatus(SuggestionStatus.ACCEPTED);
        suggestion.setDecidedAt(Instant.now());
        return new SuggestionDto(suggestionRepository.save(suggestion));
    }

    @Override
    @Transactional
    public SuggestionDto discard(UUID ownerId, UUID suggestionId) {
        AiSuggestion suggestion = suggestionRepository.findByIdAndUserId(suggestionId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion", "id", suggestionId));
        if (suggestion.getStatus() != SuggestionStatus.PENDING) {
            throw new BadRequestException("This suggestion has already been decided");
        }
        suggestion.setStatus(SuggestionStatus.DISCARDED);
        suggestion.setDecidedAt(Instant.now());
        return new SuggestionDto(suggestionRepository.save(suggestion));
    }

    @Override
    @Transactional(readOnly = true)
    public AiUsageDto usage(UUID ownerId) {
        int used = usageRepository
                .findByUserIdAndCreatedAtAfter(ownerId, Instant.now().minus(24, ChronoUnit.HOURS)).size();
        return new AiUsageDto(used, dailyLimit, usageRepository.totalCostMicros(ownerId), generator.isConfigured());
    }

    // ------------------------------------------------------------------ internals

    private void enforceQuota(UUID ownerId) {
        int used = usageRepository
                .findByUserIdAndCreatedAtAfter(ownerId, Instant.now().minus(24, ChronoUnit.HOURS)).size();
        if (used >= dailyLimit) {
            throw new RateLimitExceededException("Daily AI limit reached (" + dailyLimit
                    + " requests per 24 hours). Try again later.", 3600);
        }
    }

    /** The model only ever sees the owner's own content, and only what is relevant to the request. */
    private String buildContext(UUID ownerId, String feature, UUID targetId) {
        StringBuilder context = new StringBuilder();
        profileRepository.findByUserId(ownerId).ifPresent(profile -> context
                .append("Name: ").append(profile.getFullName()).append('\n')
                .append("Headline: ").append(profile.getHeadline()).append('\n')
                .append("Location: ").append(profile.getLocation() == null ? "-" : profile.getLocation()).append('\n')
                .append("Current focus: ").append(profile.getCurrentFocus() == null ? "-" : profile.getCurrentFocus()).append('\n')
                .append("Bio: ").append(profile.getBio()).append('\n'));

        if ("PROJECT_DESCRIPTION".equals(feature)) {
            if (targetId == null) {
                throw new BadRequestException("Choose a project to write a description for");
            }
            Project project = projectRepository.findByIdAndUserIdAndDeletedAtIsNull(targetId, ownerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Project", "id", targetId));
            context.append("\nProject title: ").append(project.getTitle()).append('\n')
                    .append("Category: ").append(project.getCategory() == null ? "-" : project.getCategory()).append('\n')
                    .append("Short summary: ").append(project.getShortSummary()).append('\n');
        }

        if (context.isEmpty()) {
            throw new BadRequestException("Fill in your profile first — the AI drafts from your own content");
        }
        return context.toString();
    }

    private String instructionFor(String feature) {
        return switch (feature) {
            case "PROFILE_BIO" -> "Rewrite the owner's biography in two or three sentences, first person, "
                    + "concrete and free of buzzwords. Keep every fact accurate to OWNER CONTENT.";
            case "PROFILE_HEADLINE" -> "Write a single professional headline, at most 90 characters, "
                    + "stating what the owner does and for whom. No emoji, no trailing period.";
            case "PROJECT_DESCRIPTION" -> "Write a project description of 60 to 120 words for a portfolio: "
                    + "what it does, the problem it solves, and the notable engineering decision. "
                    + "Use only facts from OWNER CONTENT.";
            default -> "Draft the requested text.";
        };
    }

    private void recordUsage(UUID ownerId, String feature, AiTextGenerator.Draft draft) {
        AiUsageEvent event = new AiUsageEvent();
        event.setUserId(ownerId);
        event.setFeature(feature);
        event.setModel(draft.model());
        event.setInputChars(draft.inputChars());
        event.setOutputChars(draft.outputChars());
        long chars = (long) draft.inputChars() + draft.outputChars();
        event.setCostMicros(costMicrosPerThousandChars <= 0 ? 0
                : Math.round(chars * costMicrosPerThousandChars / 1000.0));
        usageRepository.save(event);
    }
}
