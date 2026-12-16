package com.raviranjan.os.payment;

import java.util.Map;

/**
 * Payment provider port.
 *
 * <p>Billing is written against this interface so the provider stays reversible: the sandbox
 * implementation below works with no account and no keys, and a real provider (Razorpay, Stripe)
 * is another bean with the same three methods.</p>
 */
public interface PaymentProvider {

    String name();

    /** Creates a checkout the browser can be sent to. */
    CheckoutSession createCheckout(CheckoutRequest request);

    /**
     * Verifies a webhook and returns the event it carries. Must throw when the signature does not
     * match — a webhook that is not verified must never reach the billing service.
     */
    PaymentEvent parseWebhook(String payload, String signature);

    record CheckoutRequest(String providerRef, int amountCents, String currency, String description,
                           Map<String, String> metadata) {
    }

    record CheckoutSession(String providerRef, String redirectUrl) {
    }

    record PaymentEvent(String eventId, String providerRef, String type, String status,
                        Map<String, String> metadata) {
    }
}
