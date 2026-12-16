package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.writing.OwnedArticleDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedArticleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me/articles")
@Tag(name = "My Articles", description = "Owner-scoped articles")
public class OwnedArticleController {

    private final OwnedArticleService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedArticleController(OwnedArticleService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "List my articles")
    public ResponseEntity<ApiResponse<List<OwnedArticleDto>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.list(ownershipGuard.requireUserId())));
    }

    @PostMapping
    @Operation(summary = "Add a article")
    public ResponseEntity<ApiResponse<OwnedArticleDto>> create(@RequestBody OwnedArticleDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Article added.",
                service.create(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a article")
    public ResponseEntity<ApiResponse<OwnedArticleDto>> update(@PathVariable UUID id, @RequestBody OwnedArticleDto request) {
        return ResponseEntity.ok(ApiResponse.success("Article updated.",
                service.update(ownershipGuard.requireUserId(), id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a article")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(ownershipGuard.requireUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Article deleted.", null));
    }
}
