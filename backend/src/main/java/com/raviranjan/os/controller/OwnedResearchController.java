package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.research.ResearchDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedResearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me/research")
@Tag(name = "My Research", description = "Owner-scoped papers")
public class OwnedResearchController {

    private final OwnedResearchService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedResearchController(OwnedResearchService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my papers")
    public ResponseEntity<ApiResponse<List<ResearchDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list(ownershipGuard.requireUserId())));
    }

    @PostMapping
    @Operation(summary = "Add a paper")
    public ResponseEntity<ApiResponse<ResearchDto>> create(@RequestBody ResearchDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Research added.",
                service.create(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a paper")
    public ResponseEntity<ApiResponse<ResearchDto>> update(@PathVariable UUID id, @RequestBody ResearchDto request) {
        return ResponseEntity.ok(ApiResponse.success("Research updated.",
                service.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a paper")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Research deleted.", null));
    }
}
