package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.career.CertificationDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedCertificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** The signed-in owner's certifications. */
@RestController
@RequestMapping("/api/v1/me/certifications")
@Tag(name = "My Certifications", description = "Owner-scoped certifications")
public class OwnedCertificationController {

    private final OwnedCertificationService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedCertificationController(OwnedCertificationService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my certifications")
    public ResponseEntity<ApiResponse<List<CertificationDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list(ownershipGuard.requireUserId())));
    }

    @PostMapping
    @Operation(summary = "Add a certification")
    public ResponseEntity<ApiResponse<CertificationDto>> create(@RequestBody CertificationDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Certification added.",
                service.create(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a certification")
    public ResponseEntity<ApiResponse<CertificationDto>> update(@PathVariable UUID id, @RequestBody CertificationDto request) {
        return ResponseEntity.ok(ApiResponse.success("Certification updated.",
                service.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a certification")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Certification deleted.", null));
    }
}
