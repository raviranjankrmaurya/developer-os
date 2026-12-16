package com.raviranjan.os.service;

import com.raviranjan.os.domain.entity.Entitlement;
import com.raviranjan.os.domain.entity.PortfolioTemplate;
import com.raviranjan.os.repository.EntitlementRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * The single place that decides whether a user may use a template.
 *
 * <p>Kept apart from both the template service and the billing service so neither has to depend on
 * the other: a free template is open to everyone, a paid one needs a live entitlement.</p>
 */
@Component
public class TemplateAccessPolicy {

    private final EntitlementRepository entitlementRepository;

    public TemplateAccessPolicy(EntitlementRepository entitlementRepository) {
        this.entitlementRepository = entitlementRepository;
    }

    public boolean canUse(UUID userId, PortfolioTemplate template) {
        if (template.getPriceCents() <= 0) {
            return true;
        }
        Instant now = Instant.now();
        return entitlementRepository.findByUserId(userId).stream()
                .filter(entitlement -> entitlement.getTemplateId().equals(template.getId()))
                .anyMatch(entitlement -> entitlement.isActiveAt(now));
    }

    public boolean hasPermanentAccess(UUID userId, PortfolioTemplate template) {
        return entitlementRepository.findByUserIdAndTemplateIdAndSource(
                        userId, template.getId(), com.raviranjan.os.domain.enums.EntitlementSource.PURCHASE)
                .map(entitlement -> entitlement.isActiveAt(Instant.now()))
                .orElse(false);
    }
}
