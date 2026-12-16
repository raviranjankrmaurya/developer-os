package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.ai.AiUsageDto;
import com.raviranjan.os.dto.ai.SuggestionDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.AiStudioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The owner's AI Studio. Every draft is inert until it is accepted, so the model can never
 * overwrite content on its own.
 */
@RestController
@RequestMapping("/api/v1/me/ai")
@Tag(name = "AI Studio", description = "Draft content with AI, then accept or discard it")
public class AiStudioController {

    private final AiStudioService aiStudioService;
    private final OwnershipGuard ownershipGuard;

    public AiStudioController(AiStudioService aiStudioService, OwnershipGuard ownershipGuard) {
        this.aiStudioService = aiStudioService;
        this.ownershipGuard = ownershipGuard;
    }

    @PostMapping("/suggestions")
    @Operation(summary = "Draft content; nothing is applied yet")
    public ResponseEntity<ApiResponse<SuggestionDto>> draft(@RequestBody Map<String, String> body) {
        UUID targetId = body.get("targetId") == null || body.get("targetId").isBlank()
                ? null : UUID.fromString(body.get("targetId"));
        SuggestionDto suggestion = aiStudioService.draft(
                ownershipGuard.requireUserId(), body.get("feature"), targetId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Draft created. Review it before accepting.", suggestion));
    }

    @GetMapping("/suggestions")
    @Operation(summary = "My drafts")
    public ResponseEntity<ApiResponse<List<SuggestionDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(aiStudioService.list(ownershipGuard.requireUserId())));
    }

    @PostMapping("/suggestions/{id}/accept")
    @Operation(summary = "Apply a draft to its target")
    public ResponseEntity<ApiResponse<SuggestionDto>> accept(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Applied.",
                aiStudioService.accept(ownershipGuard.requireUserId(), id)));
    }

    @PostMapping("/suggestions/{id}/discard")
    @Operation(summary = "Throw a draft away")
    public ResponseEntity<ApiResponse<SuggestionDto>> discard(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Discarded.",
                aiStudioService.discard(ownershipGuard.requireUserId(), id)));
    }

    @GetMapping("/usage")
    @Operation(summary = "My AI usage and remaining quota")
    public ResponseEntity<ApiResponse<AiUsageDto>> usage() {
        return ResponseEntity.ok(ApiResponse.success(aiStudioService.usage(ownershipGuard.requireUserId())));
    }
}
