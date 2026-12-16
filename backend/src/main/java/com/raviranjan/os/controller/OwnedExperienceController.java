package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.career.ExperienceDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedExperienceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** The signed-in owner's experience. */
@RestController
@RequestMapping("/api/v1/me/experiences")
@Tag(name = "My Experience", description = "Owner-scoped experience")
public class OwnedExperienceController {

    private final OwnedExperienceService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedExperienceController(OwnedExperienceService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my experience")
    public ResponseEntity<ApiResponse<List<ExperienceDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list(ownershipGuard.requireUserId())));
    }

    @PostMapping
    @Operation(summary = "Add a experience")
    public ResponseEntity<ApiResponse<ExperienceDto>> create(@RequestBody ExperienceDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Experience added.",
                service.create(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a experience")
    public ResponseEntity<ApiResponse<ExperienceDto>> update(@PathVariable UUID id, @RequestBody ExperienceDto request) {
        return ResponseEntity.ok(ApiResponse.success("Experience updated.",
                service.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a experience")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Experience deleted.", null));
    }
}
