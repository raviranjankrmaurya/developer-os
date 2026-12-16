package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.skill.SkillDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedSkillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** The signed-in owner's skills. */
@RestController
@RequestMapping("/api/v1/me/skills")
@Tag(name = "My Skills", description = "Owner-scoped skills")
public class OwnedSkillController {

    private final OwnedSkillService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedSkillController(OwnedSkillService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my skills")
    public ResponseEntity<ApiResponse<List<SkillDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list(ownershipGuard.requireUserId())));
    }

    @PostMapping
    @Operation(summary = "Add a skill")
    public ResponseEntity<ApiResponse<SkillDto>> create(@RequestBody SkillDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Skill added.",
                service.create(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a skill")
    public ResponseEntity<ApiResponse<SkillDto>> update(@PathVariable UUID id, @RequestBody SkillDto request) {
        return ResponseEntity.ok(ApiResponse.success("Skill updated.",
                service.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a skill")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Skill deleted.", null));
    }
}
