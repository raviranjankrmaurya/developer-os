package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.lab.LabExperimentDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedLabService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me/lab")
@Tag(name = "My Engineering Lab", description = "Owner-scoped experiments")
public class OwnedLabController {

    private final OwnedLabService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedLabController(OwnedLabService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my experiments")
    public ResponseEntity<ApiResponse<List<LabExperimentDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list(ownershipGuard.requireUserId())));
    }

    @PostMapping
    @Operation(summary = "Add a experiment")
    public ResponseEntity<ApiResponse<LabExperimentDto>> create(@RequestBody LabExperimentDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("LabExperiment added.",
                service.create(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a experiment")
    public ResponseEntity<ApiResponse<LabExperimentDto>> update(@PathVariable UUID id, @RequestBody LabExperimentDto request) {
        return ResponseEntity.ok(ApiResponse.success("LabExperiment updated.",
                service.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a experiment")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("LabExperiment deleted.", null));
    }
}
