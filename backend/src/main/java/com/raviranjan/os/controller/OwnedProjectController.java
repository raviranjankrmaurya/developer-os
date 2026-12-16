package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.common.PageResponse;
import com.raviranjan.os.dto.user.OwnedProjectRequest;
import com.raviranjan.os.dto.user.OwnedProjectResponse;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * The signed-in owner's projects. The owner id comes from the authenticated principal only —
 * no endpoint here accepts a user id from the caller.
 */
@RestController
@RequestMapping("/api/v1/me/projects")
@Tag(name = "My Projects", description = "A portfolio owner's own projects")
public class OwnedProjectController {

    private final OwnedProjectService projectService;
    private final OwnershipGuard ownershipGuard;

    public OwnedProjectController(OwnedProjectService projectService, OwnershipGuard ownershipGuard) {
        this.projectService = projectService;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my projects")
    public ResponseEntity<ApiResponse<PageResponse<OwnedProjectResponse>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by("displayOrder").ascending());
        var result = projectService.list(ownershipGuard.requireUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(result)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one of my projects")
    public ResponseEntity<ApiResponse<OwnedProjectResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(
                projectService.get(ownershipGuard.requireUserId(), id)));
    }

    @PostMapping
    @Operation(summary = "Create a project")
    public ResponseEntity<ApiResponse<OwnedProjectResponse>> create(
            @Valid @RequestBody OwnedProjectRequest request) {
        var created = projectService.create(ownershipGuard.requireUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Project created.", created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update one of my projects")
    public ResponseEntity<ApiResponse<OwnedProjectResponse>> update(
            @PathVariable UUID id, @Valid @RequestBody OwnedProjectRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Project updated.",
                projectService.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete one of my projects")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        projectService.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Project deleted.", null));
    }
}
