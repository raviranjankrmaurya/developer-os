package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.PortfolioTemplate;
import com.raviranjan.os.domain.entity.UserTemplatePreference;
import com.raviranjan.os.domain.enums.TemplateStatus;
import com.raviranjan.os.dto.portfolio.TemplateDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.exception.PaymentRequiredException;
import com.raviranjan.os.repository.PortfolioTemplateRepository;
import com.raviranjan.os.repository.UserTemplatePreferenceRepository;
import com.raviranjan.os.service.TemplateCatalog;
import com.raviranjan.os.service.TemplateAccessPolicy;
import com.raviranjan.os.service.TemplateRegistry;
import com.raviranjan.os.service.TemplateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class TemplateServiceImpl implements TemplateService {

    private static final Logger log = LoggerFactory.getLogger(TemplateServiceImpl.class);

    private final PortfolioTemplateRepository templateRepository;
    private final UserTemplatePreferenceRepository preferenceRepository;
    private final TemplateRegistry registry;
    private final TemplateAccessPolicy accessPolicy;

    public TemplateServiceImpl(PortfolioTemplateRepository templateRepository,
                               UserTemplatePreferenceRepository preferenceRepository,
                               TemplateRegistry registry,
                               TemplateAccessPolicy accessPolicy) {
        this.templateRepository = templateRepository;
        this.preferenceRepository = preferenceRepository;
        this.registry = registry;
        this.accessPolicy = accessPolicy;
    }

    /**
     * Inserts any shipped template that is missing from the table, so the picker is never empty on
     * a database whose schema was created by Hibernate rather than by the Flyway seed.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void ensureCatalog() {
        for (TemplateCatalog.Entry entry : TemplateCatalog.ENTRIES) {
            if (templateRepository.findBySlug(entry.slug()).isPresent()) {
                continue;
            }
            PortfolioTemplate template = new PortfolioTemplate();
            template.setSlug(entry.slug());
            template.setName(entry.name());
            template.setDescription(entry.description());
            template.setCategory(entry.category());
            template.setSortOrder(entry.sortOrder());
            template.setStatus(TemplateStatus.PUBLISHED);
            template.setPriceCents(0);
            template.setCurrentVersion(1);
            templateRepository.save(template);
            log.info("[templates] registered {}", entry.slug());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<TemplateDto> availableTemplates() {
        return templateRepository.findByStatusOrderBySortOrderAsc(TemplateStatus.PUBLISHED).stream()
                // A published row without a shipped component is not selectable.
                .filter(template -> registry.isSupported(template.getSlug()))
                .map(TemplateDto::new)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public String currentSlug(UUID ownerId) {
        return preferenceRepository.findByUserId(ownerId)
                .flatMap(preference -> templateRepository.findById(preference.getTemplateId()))
                .map(PortfolioTemplate::getSlug)
                .map(registry::resolveOrDefault)
                .orElse(TemplateRegistry.DEFAULT_SLUG);
    }

    @Override
    @Transactional
    public String select(UUID ownerId, String slug) {
        String requested = slug == null ? "" : slug.trim().toLowerCase(java.util.Locale.ROOT);
        if (!registry.isSupported(requested)) {
            throw new BadRequestException("Unknown template: " + slug);
        }
        PortfolioTemplate template = templateRepository.findBySlug(requested)
                .filter(t -> t.getStatus() == TemplateStatus.PUBLISHED)
                .orElseThrow(() -> new BadRequestException("That template is not available"));
        if (!accessPolicy.canUse(ownerId, template)) {
            throw new PaymentRequiredException("This template needs to be purchased before you can use it");
        }

        UserTemplatePreference preference = preferenceRepository.findByUserId(ownerId)
                .orElseGet(() -> {
                    UserTemplatePreference created = new UserTemplatePreference();
                    created.setUserId(ownerId);
                    return created;
                });
        preference.setTemplateId(template.getId());
        preferenceRepository.save(preference);
        return template.getSlug();
    }
}
