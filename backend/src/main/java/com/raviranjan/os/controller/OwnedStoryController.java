package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.story.ContributionStoryDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedStoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me/stories")
@Tag(name = "My Contribution Stories", description = "Owner-scoped storys")
public class OwnedStoryController {

    private final OwnedStoryService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedStoryController(OwnedStoryService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my storys")
    public ResponseEntity<ApiResponse<List<ContributionStoryDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list(ownershipGuard.requireUserId())));
    }

    @PostMapping
    @Operation(summary = "Add a story")
    public ResponseEntity<ApiResponse<ContributionStoryDto>> create(@RequestBody ContributionStoryDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("ContributionStory added.",
                service.create(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a story")
    public ResponseEntity<ApiResponse<ContributionStoryDto>> update(@PathVariable UUID id, @RequestBody ContributionStoryDto request) {
        return ResponseEntity.ok(ApiResponse.success("ContributionStory updated.",
                service.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a story")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("ContributionStory deleted.", null));
    }
}
