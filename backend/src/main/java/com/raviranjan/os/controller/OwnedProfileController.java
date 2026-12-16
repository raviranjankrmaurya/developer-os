package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.profile.ProfileDto;
import com.raviranjan.os.dto.profile.SocialLinkDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** The signed-in owner's profile and social links. */
@RestController
@RequestMapping("/api/v1/me/profile")
@Tag(name = "My Profile", description = "Owner-scoped profile and social links")
public class OwnedProfileController {

    private final OwnedProfileService service;
    private final OwnershipGuard ownershipGuard;

    public OwnedProfileController(OwnedProfileService service, OwnershipGuard ownershipGuard) {
        this.service = service;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    @Operation(summary = "My profile")
    public ResponseEntity<ApiResponse<ProfileDto>> get() {
        return ResponseEntity.ok(ApiResponse.success(service.get(ownershipGuard.requireUserId())));
    }

    @PutMapping
    @Operation(summary = "Update my profile")
    public ResponseEntity<ApiResponse<ProfileDto>> update(@RequestBody ProfileDto request) {
        return ResponseEntity.ok(ApiResponse.success("Profile updated.",
                service.update(ownershipGuard.requireUserId(), request)));
    }

    @PutMapping("/social-links")
    @Operation(summary = "Replace my social links")
    public ResponseEntity<ApiResponse<List<SocialLinkDto>>> replaceSocialLinks(@RequestBody List<SocialLinkDto> links) {
        return ResponseEntity.ok(ApiResponse.success("Social links updated.",
                service.replaceSocialLinks(ownershipGuard.requireUserId(), links)));
    }
}
