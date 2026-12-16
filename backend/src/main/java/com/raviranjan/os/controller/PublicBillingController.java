package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.billing.PlanDto;
import com.raviranjan.os.service.BillingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Public pricing, and the payment provider's webhook. */
@RestController
@RequestMapping("/api/public/billing")
@Tag(name = "Public billing", description = "Plans and the provider webhook")
public class PublicBillingController {

    private final BillingService billingService;

    public PublicBillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping("/plans")
    @Operation(summary = "Subscription plans")
    public ResponseEntity<ApiResponse<List<PlanDto>>> plans() {
        return ResponseEntity.ok(ApiResponse.success(billingService.plans()));
    }

    /**
     * Webhook entry point. Unauthenticated by nature, so the signature is the authentication:
     * nothing is applied unless the provider's signature verifies.
     */
    @PostMapping("/webhook/{provider}")
    @Operation(summary = "Payment provider webhook")
    public ResponseEntity<ApiResponse<Map<String, Object>>> webhook(
            @PathVariable String provider,
            @RequestBody String payload,
            @RequestHeader(name = "X-Signature", required = false) String signature) {
        billingService.handleWebhook(provider, payload, signature);
        return ResponseEntity.ok(ApiResponse.success(Map.of("received", true)));
    }
}
