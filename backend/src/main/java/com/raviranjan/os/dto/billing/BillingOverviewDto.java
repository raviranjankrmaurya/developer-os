package com.raviranjan.os.dto.billing;

import java.time.Instant;
import java.util.List;

/** Everything the billing screen needs, in one call. */
public class BillingOverviewDto {

    public record SubscriptionView(String planCode, String status, Instant currentPeriodEnd,
                                   boolean cancelAtPeriodEnd) {
    }

    public record PurchaseView(String templateSlug, Instant purchasedAt) {
    }

    public record EntitlementView(String templateSlug, String source, Instant expiresAt, boolean active) {
    }

    public record TransactionView(String providerRef, String kind, String status, int amountCents,
                                  String currency, Instant createdAt) {
    }

    private final SubscriptionView subscription;
    private final List<PurchaseView> purchases;
    private final List<EntitlementView> entitlements;
    private final List<TransactionView> transactions;

    public BillingOverviewDto(SubscriptionView subscription, List<PurchaseView> purchases,
                              List<EntitlementView> entitlements, List<TransactionView> transactions) {
        this.subscription = subscription;
        this.purchases = purchases;
        this.entitlements = entitlements;
        this.transactions = transactions;
    }

    public SubscriptionView getSubscription() { return subscription; }
    public List<PurchaseView> getPurchases() { return purchases; }
    public List<EntitlementView> getEntitlements() { return entitlements; }
    public List<TransactionView> getTransactions() { return transactions; }
}
