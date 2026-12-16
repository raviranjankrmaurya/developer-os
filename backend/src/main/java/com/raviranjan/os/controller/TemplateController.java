package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.portfolio.TemplateDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.TemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Templates", description = "Portfolio presentation layers")
public class TemplateController {

    private final TemplateService templateService;
    private final OwnershipGuard ownershipGuard;

    public TemplateController(TemplateService templateService, OwnershipGuard ownershipGuard) {
        this.templateService = templateService;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping("/api/public/templates")
    @Operation(summary = "Templates that can be selected")
    public ResponseEntity<ApiResponse<List<TemplateDto>>> available() {
        return ResponseEntity.ok(ApiResponse.success(templateService.availableTemplates()));
    }

    @GetMapping("/api/v1/me/template")
    @Operation(summary = "The template my portfolio uses")
    public ResponseEntity<ApiResponse<Map<String, String>>> current() {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("slug", templateService.currentSlug(ownershipGuard.requireUserId()))));
    }

    @PutMapping("/api/v1/me/template")
    @Operation(summary = "Choose a template")
    public ResponseEntity<ApiResponse<Map<String, String>>> select(@RequestBody Map<String, String> body) {
        String slug = templateService.select(ownershipGuard.requireUserId(), body.get("slug"));
        return ResponseEntity.ok(ApiResponse.success("Template updated.", Map.of("slug", slug)));
    }
}
