package com.raviranjan.os.payment;

import com.raviranjan.os.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

/**
 * A provider that needs no account: it hands back a local checkout URL and verifies webhooks with
 * an HMAC of the raw body.
 *
 * <p>This is a real, working implementation of the contract, not a stub — the same code path runs
 * for a real provider, only the signature scheme and the redirect target change. It is labelled
 * sandbox everywhere it surfaces so nobody mistakes it for a live payment.</p>
 */
@Component
public class SandboxPaymentProvider implements PaymentProvider {

    private final String secret;

    public SandboxPaymentProvider(@Value("${app.billing.webhook-secret:}") String secret) {
        this.secret = secret;
    }

    @Override
    public String name() {
        return "sandbox";
    }

    @Override
    public CheckoutSession createCheckout(CheckoutRequest request) {
        // A real provider returns a hosted checkout URL; the sandbox sends the browser to a local
        // page that explains what would happen next.
        return new CheckoutSession(request.providerRef(), "/checkout/sandbox?ref=" + request.providerRef());
    }

    @Override
    public PaymentEvent parseWebhook(String payload, String signature) {
        if (secret == null || secret.isBlank()) {
            throw new BadRequestException("Billing webhooks are not configured: set APP_BILLING_WEBHOOK_SECRET");
        }
        String expected = sign(payload);
        if (signature == null || !MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), signature.trim().getBytes(StandardCharsets.UTF_8))) {
            throw new BadRequestException("Invalid webhook signature");
        }
        // Payload shape: JSON with eventId, providerRef, type, status, metadata.
        return JsonWebhook.parse(payload);
    }

    /** Signature scheme: hex HMAC-SHA256 of the raw request body. */
    public String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Could not sign the webhook payload", e);
        }
    }

    static String base64(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
