package com.raviranjan.os.service;

import com.raviranjan.os.dto.billing.BillingOverviewDto;
import com.raviranjan.os.dto.billing.CheckoutDto;
import com.raviranjan.os.dto.billing.PlanDto;

import java.util.List;
import java.util.UUID;

public interface BillingService {

    List<PlanDto> plans();

    CheckoutDto startTemplatePurchase(UUID userId, String templateSlug);

    CheckoutDto startSubscription(UUID userId, String planCode);

    void cancelSubscription(UUID userId);

    BillingOverviewDto overview(UUID userId);

    /** Verifies and applies a provider webhook. Idempotent per payment event. */
    void handleWebhook(String provider, String payload, String signature);

    /**
     * Development affordance: signs and delivers the provider's payment webhook for the caller's
     * own pending transaction, so the sandbox checkout can be completed without a real provider.
     * Disabled unless {@code app.billing.sandbox-confirm-enabled} is true.
     */
    void confirmSandboxPayment(UUID userId, String providerRef);
}
