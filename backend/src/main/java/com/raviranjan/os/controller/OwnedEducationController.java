package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.career.EducationDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedEducationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** The signed-in owner's education. */
@RestController
@RequestMapping("/api/v1/me/education")
@Tag(name = "My Education", description = "Owner-scoped education")
public class OwnedEducationController {

    private final OwnedEducationService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedEducationController(OwnedEducationService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my education")
    public ResponseEntity<ApiResponse<List<EducationDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list(ownershipGuard.requireUserId())));
    }

    @PostMapping
    @Operation(summary = "Add a education")
    public ResponseEntity<ApiResponse<EducationDto>> create(@RequestBody EducationDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Education added.",
                service.create(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a education")
    public ResponseEntity<ApiResponse<EducationDto>> update(@PathVariable UUID id, @RequestBody EducationDto request) {
        return ResponseEntity.ok(ApiResponse.success("Education updated.",
                service.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a education")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Education deleted.", null));
    }
}
