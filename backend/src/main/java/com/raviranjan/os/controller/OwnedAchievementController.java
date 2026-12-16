package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.career.AchievementDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedAchievementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** The signed-in owner's achievements. */
@RestController
@RequestMapping("/api/v1/me/achievements")
@Tag(name = "My Achievements", description = "Owner-scoped achievements")
public class OwnedAchievementController {

    private final OwnedAchievementService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedAchievementController(OwnedAchievementService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my achievements")
    public ResponseEntity<ApiResponse<List<AchievementDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list(ownershipGuard.requireUserId())));
    }

    @PostMapping
    @Operation(summary = "Add a achievement")
    public ResponseEntity<ApiResponse<AchievementDto>> create(@RequestBody AchievementDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Achievement added.",
                service.create(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a achievement")
    public ResponseEntity<ApiResponse<AchievementDto>> update(@PathVariable UUID id, @RequestBody AchievementDto request) {
        return ResponseEntity.ok(ApiResponse.success("Achievement updated.",
                service.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a achievement")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Achievement deleted.", null));
    }
}
