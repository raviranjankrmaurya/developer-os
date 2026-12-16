package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.*;
import com.raviranjan.os.domain.enums.*;
import com.raviranjan.os.dto.billing.BillingOverviewDto;
import com.raviranjan.os.dto.billing.CheckoutDto;
import com.raviranjan.os.dto.billing.PlanDto;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.exception.ResourceNotFoundException;
import com.raviranjan.os.payment.PaymentProvider;
import com.raviranjan.os.repository.*;
import com.raviranjan.os.service.BillingService;
import com.raviranjan.os.service.TemplateRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class BillingServiceImpl implements BillingService {

    private static final Logger log = LoggerFactory.getLogger(BillingServiceImpl.class);

    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final TransactionRepository transactionRepository;
    private final TemplatePurchaseRepository purchaseRepository;
    private final EntitlementRepository entitlementRepository;
    private final PortfolioTemplateRepository templateRepository;
    private final TemplateRegistry registry;
    private final PaymentProvider provider;

    @org.springframework.beans.factory.annotation.Value("${app.billing.webhook-secret:}")
    private String webhookSecret;

    @org.springframework.beans.factory.annotation.Value("${app.billing.sandbox-confirm-enabled:false}")
    private boolean sandboxConfirmEnabled;

    public BillingServiceImpl(SubscriptionPlanRepository planRepository,
                              SubscriptionRepository subscriptionRepository,
                              TransactionRepository transactionRepository,
                              TemplatePurchaseRepository purchaseRepository,
                              EntitlementRepository entitlementRepository,
                              PortfolioTemplateRepository templateRepository,
                              TemplateRegistry registry,
                              PaymentProvider provider) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.transactionRepository = transactionRepository;
        this.purchaseRepository = purchaseRepository;
        this.entitlementRepository = entitlementRepository;
        this.templateRepository = templateRepository;
        this.registry = registry;
        this.provider = provider;
    }

    /**
     * Inserts the default plan when none exists, so pricing is never empty on a database whose
     * schema was created by Hibernate rather than by the Flyway seed.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void ensurePlans() {
        if (!planRepository.findByCode("pro").isPresent()) {
            SubscriptionPlan plan = new SubscriptionPlan();
            plan.setCode("pro");
            plan.setName("Pro");
            plan.setDescription("Every paid template, for as long as the subscription is active.");
            plan.setPriceCents(29900);
            plan.setInterval("MONTH");
            plan.setPeriodDays(30);
            plan.setActive(true);
            planRepository.save(plan);
            log.info("[billing] registered default plan pro");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanDto> plans() {
        return planRepository.findByActiveTrueOrderBySortOrderAsc().stream().map(PlanDto::new).toList();
    }

    @Override
    @Transactional
    public CheckoutDto startTemplatePurchase(UUID userId, String templateSlug) {
        String slug = templateSlug == null ? "" : templateSlug.trim().toLowerCase(java.util.Locale.ROOT);
        if (!registry.isSupported(slug)) {
            throw new BadRequestException("Unknown template: " + templateSlug);
        }
        PortfolioTemplate template = templateRepository.findBySlug(slug)
                .filter(t -> t.getStatus() == TemplateStatus.PUBLISHED)
                .orElseThrow(() -> new BadRequestException("That template is not available"));
        if (template.getPriceCents() <= 0) {
            throw new BadRequestException("That template is free — select it instead of buying it");
        }
        if (purchaseRepository.findByUserIdAndTemplateId(userId, template.getId()).isPresent()) {
            throw new BadRequestException("You already own this template");
        }

        Transaction transaction = new Transaction();
        transaction.setUserId(userId);
        transaction.setKind(TransactionKind.TEMPLATE_PURCHASE);
        transaction.setProvider(provider.name());
        transaction.setProviderRef(newRef("tx"));
        transaction.setAmountCents(template.getPriceCents());
        transaction.setTemplateSlug(slug);
        transactionRepository.save(transaction);

        return checkout(transaction, "Template: " + template.getName(), Map.of("templateSlug", slug));
    }

    @Override
    @Transactional
    public CheckoutDto startSubscription(UUID userId, String planCode) {
        SubscriptionPlan plan = planRepository.findByCode(planCode == null ? "" : planCode.trim())
                .filter(SubscriptionPlan::isActive)
                .orElseThrow(() -> new BadRequestException("Unknown plan: " + planCode));

        Transaction transaction = new Transaction();
        transaction.setUserId(userId);
        transaction.setKind(TransactionKind.SUBSCRIPTION);
        transaction.setProvider(provider.name());
        transaction.setProviderRef(newRef("tx"));
        transaction.setAmountCents(plan.getPriceCents());
        transaction.setPlanCode(plan.getCode());
        transactionRepository.save(transaction);

        return checkout(transaction, "Subscription: " + plan.getName(), Map.of("planCode", plan.getCode()));
    }

    @Override
    @Transactional
    public void cancelSubscription(UUID userId) {
        Subscription subscription = subscriptionRepository
                .findFirstByUserIdAndStatusInOrderByCreatedAtDesc(userId, List.of(SubscriptionStatus.ACTIVE))
                .orElseThrow(() -> new BadRequestException("You do not have an active subscription"));
        // Cancel at period end: access continues until the paid period runs out.
        subscription.setCancelledAt(Instant.now());
        subscriptionRepository.save(subscription);
    }

    @Override
    @Transactional(readOnly = true)
    public BillingOverviewDto overview(UUID userId) {
        Instant now = Instant.now();

        BillingOverviewDto.SubscriptionView subscription = subscriptionRepository
                .findFirstByUserIdOrderByCreatedAtDesc(userId)
                .map(sub -> new BillingOverviewDto.SubscriptionView(
                        planRepository.findById(sub.getPlanId()).map(SubscriptionPlan::getCode).orElse(null),
                        sub.getStatus().name(),
                        sub.getCurrentPeriodEnd(),
                        sub.getCancelledAt() != null))
                .orElse(null);

        List<BillingOverviewDto.PurchaseView> purchases = purchaseRepository.findByUserId(userId).stream()
                .map(purchase -> new BillingOverviewDto.PurchaseView(
                        templateRepository.findById(purchase.getTemplateId())
                                .map(PortfolioTemplate::getSlug).orElse(null),
                        purchase.getCreatedAt()))
                .toList();

        List<BillingOverviewDto.EntitlementView> entitlements = entitlementRepository.findByUserId(userId).stream()
                .map(entitlement -> new BillingOverviewDto.EntitlementView(
                        templateRepository.findById(entitlement.getTemplateId())
                                .map(PortfolioTemplate::getSlug).orElse(null),
                        entitlement.getSource().name(),
                        entitlement.getExpiresAt(),
                        entitlement.isActiveAt(now)))
                .toList();

        List<BillingOverviewDto.TransactionView> transactions = transactionRepository
                .findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(tx -> new BillingOverviewDto.TransactionView(tx.getProviderRef(), tx.getKind().name(),
                        tx.getStatus().name(), tx.getAmountCents(), tx.getCurrency(), tx.getCreatedAt()))
                .toList();

        return new BillingOverviewDto(subscription, purchases, entitlements, transactions);
    }

    @Override
    @Transactional
    public void handleWebhook(String providerName, String payload, String signature) {
        if (!provider.name().equalsIgnoreCase(providerName)) {
            throw new BadRequestException("Unknown payment provider: " + providerName);
        }
        // Verification happens here, before any state changes.
        PaymentProvider.PaymentEvent event = provider.parseWebhook(payload, signature);

        Transaction transaction = transactionRepository.findByProviderRef(event.providerRef())
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", "providerRef", event.providerRef()));

        // Idempotency belongs to the payment event, not to the transaction: one transaction carries
        // several lifecycle events (captured, cancelled, expired), so only a repeated *payment*
        // is a duplicate. Re-applying an end-of-life event is naturally harmless.
        switch (event.type()) {
            case "payment.captured" -> {
                if (transaction.getStatus() == TransactionStatus.PAID) {
                    log.info("[billing] ignoring duplicate payment {} for {}", event.eventId(), event.providerRef());
                    return;
                }
                fulfil(transaction, event);
            }
            case "payment.failed" -> {
                transaction.setStatus(TransactionStatus.FAILED);
                transactionRepository.save(transaction);
            }
            case "subscription.cancelled", "subscription.expired" -> endSubscription(transaction, event);
            default -> log.info("[billing] unhandled webhook type {}", event.type());
        }
    }

    @Override
    @Transactional
    public void confirmSandboxPayment(UUID userId, String providerRef) {
        if (!sandboxConfirmEnabled) {
            throw new BadRequestException("Sandbox confirmation is disabled");
        }
        if (!"sandbox".equals(provider.name())) {
            throw new BadRequestException("Sandbox confirmation only applies to the sandbox provider");
        }
        Transaction transaction = transactionRepository.findByProviderRef(providerRef)
                .filter(tx -> tx.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", "providerRef", providerRef));

        String payload = "{\"eventId\":\"evt_sandbox_" + UUID.randomUUID()
                + "\",\"providerRef\":\"" + transaction.getProviderRef()
                + "\",\"type\":\"payment.captured\",\"status\":\"ok\"}";
        handleWebhook(provider.name(), payload, signForSandbox(payload));
    }

    /** Mirrors the provider's signature scheme so the sandbox flow exercises the real path. */
    private String signForSandbox(String payload) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(
                    webhookSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
            return java.util.HexFormat.of().formatHex(
                    mac.doFinal(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign the sandbox webhook", e);
        }
    }

    // ------------------------------------------------------------------ internals

    private CheckoutDto checkout(Transaction transaction, String description, Map<String, String> metadata) {
        PaymentProvider.CheckoutSession session = provider.createCheckout(
                new PaymentProvider.CheckoutRequest(transaction.getProviderRef(), transaction.getAmountCents(),
                        transaction.getCurrency(), description, metadata));
        return new CheckoutDto(transaction.getProviderRef(), session.redirectUrl(),
                transaction.getAmountCents(), transaction.getCurrency(), provider.name());
    }

    private void fulfil(Transaction transaction, PaymentProvider.PaymentEvent event) {
        transaction.setStatus(TransactionStatus.PAID);
        transactionRepository.save(transaction);

        if (transaction.getKind() == TransactionKind.TEMPLATE_PURCHASE) {
            PortfolioTemplate template = templateRepository.findBySlug(transaction.getTemplateSlug())
                    .orElseThrow(() -> new ResourceNotFoundException("Template", "slug", transaction.getTemplateSlug()));

            if (purchaseRepository.findByUserIdAndTemplateId(transaction.getUserId(), template.getId()).isEmpty()) {
                TemplatePurchase purchase = new TemplatePurchase();
                purchase.setUserId(transaction.getUserId());
                purchase.setTemplateId(template.getId());
                purchase.setTransactionId(transaction.getId());
                purchaseRepository.save(purchase);
            }
            grantEntitlement(transaction.getUserId(), template.getId(), EntitlementSource.PURCHASE, null);
            return;
        }

        SubscriptionPlan plan = planRepository.findByCode(transaction.getPlanCode())
                .orElseThrow(() -> new ResourceNotFoundException("Plan", "code", transaction.getPlanCode()));
        Instant periodEnd = Instant.now().plus(plan.getPeriodDays(), ChronoUnit.DAYS);

        Subscription subscription = subscriptionRepository
                .findFirstByUserIdAndStatusInOrderByCreatedAtDesc(transaction.getUserId(),
                        List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.PAST_DUE))
                .orElseGet(Subscription::new);
        subscription.setUserId(transaction.getUserId());
        subscription.setPlanId(plan.getId());
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setProvider(provider.name());
        subscription.setProviderRef(event.providerRef());
        subscription.setCurrentPeriodEnd(periodEnd);
        subscription.setCancelledAt(null);
        subscriptionRepository.save(subscription);

        // Every published template is covered while the subscription is live.
        templateRepository.findByStatusOrderBySortOrderAsc(TemplateStatus.PUBLISHED).stream()
                .filter(template -> registry.isSupported(template.getSlug()))
                .filter(template -> template.getPriceCents() > 0)
                .forEach(template -> grantEntitlement(transaction.getUserId(), template.getId(),
                        EntitlementSource.SUBSCRIPTION, periodEnd));
    }

    private void endSubscription(Transaction transaction, PaymentProvider.PaymentEvent event) {
        subscriptionRepository.findFirstByUserIdAndStatusInOrderByCreatedAtDesc(transaction.getUserId(),
                        List.of(SubscriptionStatus.ACTIVE))
                .ifPresent(subscription -> {
                    subscription.setStatus(SubscriptionStatus.EXPIRED);
                    subscriptionRepository.save(subscription);
                    // Access ends; the user's content is untouched.
                    entitlementRepository.findByUserId(transaction.getUserId()).stream()
                            .filter(entitlement -> entitlement.getSource() == EntitlementSource.SUBSCRIPTION)
                            .forEach(entitlement -> {
                                entitlement.setExpiresAt(Instant.now());
                                entitlementRepository.save(entitlement);
                            });
                });
        log.info("[billing] subscription ended for user {} via {}", transaction.getUserId(), event.type());
    }

    private void grantEntitlement(UUID userId, UUID templateId, EntitlementSource source, Instant expiresAt) {
        Entitlement entitlement = entitlementRepository
                .findByUserIdAndTemplateIdAndSource(userId, templateId, source)
                .orElseGet(Entitlement::new);
        entitlement.setUserId(userId);
        entitlement.setTemplateId(templateId);
        entitlement.setSource(source);
        entitlement.setExpiresAt(expiresAt);
        entitlementRepository.save(entitlement);
    }

    private String newRef(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().replace("-", "");
    }
}
