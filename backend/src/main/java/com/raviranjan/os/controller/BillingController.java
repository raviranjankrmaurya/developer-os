package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.billing.BillingOverviewDto;
import com.raviranjan.os.dto.billing.CheckoutDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.BillingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** The signed-in owner's purchases, subscription and entitlements. */
@RestController
@RequestMapping("/api/v1/me/billing")
@Tag(name = "Billing", description = "Purchases, subscription and entitlements")
public class BillingController {

    private final BillingService billingService;
    private final OwnershipGuard ownershipGuard;

    public BillingController(BillingService billingService, OwnershipGuard ownershipGuard) {
        this.billingService = billingService;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "My billing overview")
    public ResponseEntity<ApiResponse<BillingOverviewDto>> overview() {
        return ResponseEntity.ok(ApiResponse.success(billingService.overview(ownershipGuard.requireUserId())));
    }

    @PostMapping("/templates/{slug}/checkout")
    @Operation(summary = "Start a one-time template purchase")
    public ResponseEntity<ApiResponse<CheckoutDto>> buyTemplate(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.success("Checkout created.",
                billingService.startTemplatePurchase(ownershipGuard.requireUserId(), slug)));
    }

    @PostMapping("/subscription/checkout")
    @Operation(summary = "Start a subscription checkout")
    public ResponseEntity<ApiResponse<CheckoutDto>> subscribe(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success("Checkout created.",
                billingService.startSubscription(ownershipGuard.requireUserId(), body.get("planCode"))));
    }

    @PostMapping("/sandbox/confirm/{providerRef}")
    @Operation(summary = "Sandbox only: complete a checkout without a real provider")
    public ResponseEntity<ApiResponse<Void>> confirmSandbox(@PathVariable String providerRef) {
        billingService.confirmSandboxPayment(ownershipGuard.requireUserId(), providerRef);
        return ResponseEntity.ok(ApiResponse.success("Sandbox payment confirmed.", null));
    }

    @PostMapping("/subscription/cancel")
    @Operation(summary = "Cancel at the end of the paid period")
    public ResponseEntity<ApiResponse<Void>> cancel() {
        billingService.cancelSubscription(ownershipGuard.requireUserId());
        return ResponseEntity.ok(ApiResponse.success("Subscription will end at the current period.", null));
    }
}
