package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.portfolio.PortfolioSnapshotDto;
import com.raviranjan.os.dto.portfolio.PublicationStatusDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.PortfolioPublishingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Publish, unpublish and preview the signed-in owner's portfolio. */
@RestController
@RequestMapping("/api/v1/me/portfolio")
@Tag(name = "My Portfolio — publishing", description = "Publish and preview your portfolio")
public class PortfolioPublishingController {

    private final PortfolioPublishingService publishingService;
    private final OwnershipGuard ownershipGuard;

    public PortfolioPublishingController(PortfolioPublishingService publishingService,
                                         OwnershipGuard ownershipGuard) {
        this.publishingService = publishingService;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping("/status")
    @Operation(summary = "Publication state of my portfolio")
    public ResponseEntity<ApiResponse<PublicationStatusDto>> status() {
        return ResponseEntity.ok(ApiResponse.success(publishingService.status(ownershipGuard.requireUserId())));
    }

    @PostMapping("/publish")
    @Operation(summary = "Publish the current draft")
    public ResponseEntity<ApiResponse<PortfolioSnapshotDto>> publish() {
        PortfolioSnapshotDto snapshot = publishingService.publish(ownershipGuard.requireUserId());
        return ResponseEntity.ok(ApiResponse.success("Portfolio published.", snapshot));
    }

    @PostMapping("/unpublish")
    @Operation(summary = "Take the public portfolio offline")
    public ResponseEntity<ApiResponse<Void>> unpublish() {
        publishingService.unpublish(ownershipGuard.requireUserId());
        return ResponseEntity.ok(ApiResponse.success("Portfolio unpublished.", null));
    }

    @GetMapping("/draft")
    @Operation(summary = "Exactly what publishing would publish right now")
    public ResponseEntity<ApiResponse<PortfolioSnapshotDto>> draft() {
        return ResponseEntity.ok(ApiResponse.success(publishingService.draftSnapshot(ownershipGuard.requireUserId())));
    }

    @GetMapping("/preview-token")
    @Operation(summary = "Short-lived token for opening your own draft on the public URL")
    public ResponseEntity<ApiResponse<Map<String, Object>>> previewToken() {
        String token = publishingService.createPreviewToken(ownershipGuard.requireUserId());
        return ResponseEntity.ok(ApiResponse.success(Map.of("token", token, "expiresInSeconds", 1800)));
    }
}
