package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.career.*;
import com.raviranjan.os.dto.profile.ProfileDto;
import com.raviranjan.os.dto.profile.SocialLinkDto;
import com.raviranjan.os.dto.skill.SkillDto;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.OwnedPortfolioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * The signed-in owner's portfolio content: profile, social links, experience, education, skills,
 * achievements and certifications.
 *
 * <p>The owner id is taken from the authenticated principal on every call. No endpoint here
 * accepts a user id, and a row owned by somebody else is indistinguishable from a row that does
 * not exist.</p>
 */
@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "My Portfolio", description = "A portfolio owner's own profile content")
public class OwnedPortfolioController {

    private final OwnedPortfolioService portfolioService;
    private final OwnershipGuard ownershipGuard;

    public OwnedPortfolioController(OwnedPortfolioService portfolioService, OwnershipGuard ownershipGuard) {
        this.portfolioService = portfolioService;
        this.ownershipGuard = ownershipGuard;
    }

    // ------------------------------------------------------------------ profile

    @GetMapping("/profile")
    @Operation(summary = "My profile")
    public ResponseEntity<ApiResponse<ProfileDto>> getProfile() {
        return ResponseEntity.ok(ApiResponse.success(portfolioService.getProfile(owner())));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update my profile")
    public ResponseEntity<ApiResponse<ProfileDto>> updateProfile(@RequestBody ProfileDto request) {
        return ResponseEntity.ok(ApiResponse.success("Profile updated.",
                portfolioService.updateProfile(owner(), request)));
    }

    @PutMapping("/profile/social-links")
    @Operation(summary = "Replace my social links")
    public ResponseEntity<ApiResponse<List<SocialLinkDto>>> replaceSocialLinks(
            @RequestBody List<SocialLinkDto> links) {
        return ResponseEntity.ok(ApiResponse.success("Social links updated.",
                portfolioService.replaceSocialLinks(owner(), links)));
    }

    // ------------------------------------------------------------------ experience

    @GetMapping("/experiences")
    @Operation(summary = "My experience entries")
    public ResponseEntity<ApiResponse<List<ExperienceDto>>> listExperiences() {
        return ResponseEntity.ok(ApiResponse.success(portfolioService.listExperiences(owner())));
    }

    @PostMapping("/experiences")
    @Operation(summary = "Add an experience entry")
    public ResponseEntity<ApiResponse<ExperienceDto>> createExperience(@RequestBody ExperienceDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Experience added.",
                portfolioService.createExperience(owner(), request)));
    }

    @PutMapping("/experiences/{id}")
    @Operation(summary = "Update an experience entry")
    public ResponseEntity<ApiResponse<ExperienceDto>> updateExperience(
            @PathVariable UUID id, @RequestBody ExperienceDto request) {
        return ResponseEntity.ok(ApiResponse.success("Experience updated.",
                portfolioService.updateExperience(owner(), id, request)));
    }

    @DeleteMapping("/experiences/{id}")
    @Operation(summary = "Delete an experience entry")
    public ResponseEntity<ApiResponse<Void>> deleteExperience(@PathVariable UUID id) {
        portfolioService.deleteExperience(owner(), id);
        return ResponseEntity.ok(ApiResponse.success("Experience deleted.", null));
    }

    // ------------------------------------------------------------------ education

    @GetMapping("/education")
    @Operation(summary = "My education entries")
    public ResponseEntity<ApiResponse<List<EducationDto>>> listEducation() {
        return ResponseEntity.ok(ApiResponse.success(portfolioService.listEducation(owner())));
    }

    @PostMapping("/education")
    @Operation(summary = "Add an education entry")
    public ResponseEntity<ApiResponse<EducationDto>> createEducation(@RequestBody EducationDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Education added.",
                portfolioService.createEducation(owner(), request)));
    }

    @PutMapping("/education/{id}")
    @Operation(summary = "Update an education entry")
    public ResponseEntity<ApiResponse<EducationDto>> updateEducation(
            @PathVariable UUID id, @RequestBody EducationDto request) {
        return ResponseEntity.ok(ApiResponse.success("Education updated.",
                portfolioService.updateEducation(owner(), id, request)));
    }

    @DeleteMapping("/education/{id}")
    @Operation(summary = "Delete an education entry")
    public ResponseEntity<ApiResponse<Void>> deleteEducation(@PathVariable UUID id) {
        portfolioService.deleteEducation(owner(), id);
        return ResponseEntity.ok(ApiResponse.success("Education deleted.", null));
    }

    // ------------------------------------------------------------------ skills

    @GetMapping("/skills")
    @Operation(summary = "My skills")
    public ResponseEntity<ApiResponse<List<SkillDto>>> listSkills() {
        return ResponseEntity.ok(ApiResponse.success(portfolioService.listSkills(owner())));
    }

    @PostMapping("/skills")
    @Operation(summary = "Add a skill")
    public ResponseEntity<ApiResponse<SkillDto>> createSkill(@RequestBody SkillDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Skill added.",
                portfolioService.createSkill(owner(), request)));
    }

    @PutMapping("/skills/{id}")
    @Operation(summary = "Update a skill")
    public ResponseEntity<ApiResponse<SkillDto>> updateSkill(
            @PathVariable UUID id, @RequestBody SkillDto request) {
        return ResponseEntity.ok(ApiResponse.success("Skill updated.",
                portfolioService.updateSkill(owner(), id, request)));
    }

    @DeleteMapping("/skills/{id}")
    @Operation(summary = "Delete a skill")
    public ResponseEntity<ApiResponse<Void>> deleteSkill(@PathVariable UUID id) {
        portfolioService.deleteSkill(owner(), id);
        return ResponseEntity.ok(ApiResponse.success("Skill deleted.", null));
    }

    // ------------------------------------------------------------------ achievements

    @GetMapping("/achievements")
    @Operation(summary = "My achievements")
    public ResponseEntity<ApiResponse<List<AchievementDto>>> listAchievements() {
        return ResponseEntity.ok(ApiResponse.success(portfolioService.listAchievements(owner())));
    }

    @PostMapping("/achievements")
    @Operation(summary = "Add an achievement")
    public ResponseEntity<ApiResponse<AchievementDto>> createAchievement(@RequestBody AchievementDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Achievement added.",
                portfolioService.createAchievement(owner(), request)));
    }

    @PutMapping("/achievements/{id}")
    @Operation(summary = "Update an achievement")
    public ResponseEntity<ApiResponse<AchievementDto>> updateAchievement(
            @PathVariable UUID id, @RequestBody AchievementDto request) {
        return ResponseEntity.ok(ApiResponse.success("Achievement updated.",
                portfolioService.updateAchievement(owner(), id, request)));
    }

    @DeleteMapping("/achievements/{id}")
    @Operation(summary = "Delete an achievement")
    public ResponseEntity<ApiResponse<Void>> deleteAchievement(@PathVariable UUID id) {
        portfolioService.deleteAchievement(owner(), id);
        return ResponseEntity.ok(ApiResponse.success("Achievement deleted.", null));
    }

    // ------------------------------------------------------------------ certifications

    @GetMapping("/certifications")
    @Operation(summary = "My certifications")
    public ResponseEntity<ApiResponse<List<CertificationDto>>> listCertifications() {
        return ResponseEntity.ok(ApiResponse.success(portfolioService.listCertifications(owner())));
    }

    @PostMapping("/certifications")
    @Operation(summary = "Add a certification")
    public ResponseEntity<ApiResponse<CertificationDto>> createCertification(@RequestBody CertificationDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Certification added.",
                portfolioService.createCertification(owner(), request)));
    }

    @PutMapping("/certifications/{id}")
    @Operation(summary = "Update a certification")
    public ResponseEntity<ApiResponse<CertificationDto>> updateCertification(
            @PathVariable UUID id, @RequestBody CertificationDto request) {
        return ResponseEntity.ok(ApiResponse.success("Certification updated.",
                portfolioService.updateCertification(owner(), id, request)));
    }

    @DeleteMapping("/certifications/{id}")
    @Operation(summary = "Delete a certification")
    public ResponseEntity<ApiResponse<Void>> deleteCertification(@PathVariable UUID id) {
        portfolioService.deleteCertification(owner(), id);
        return ResponseEntity.ok(ApiResponse.success("Certification deleted.", null));
    }

    private UUID owner() {
        return ownershipGuard.requireUserId();
    }
}
