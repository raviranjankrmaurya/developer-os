package com.raviranjan.os.controller;

import com.raviranjan.os.common.ApiResponse;
import com.raviranjan.os.dto.user.*;
import com.raviranjan.os.security.OwnershipGuard;
import com.raviranjan.os.service.UserAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Identity and session endpoints for portfolio owners.
 *
 * <p>Separate from {@code /api/v1/auth/**}, which belongs to the platform operator. Nothing here
 * can grant an operator role.</p>
 */
@RestController
@RequestMapping("/api/v1/account")
@Tag(name = "Account", description = "Registration, sign-in, sessions and account lifecycle")
public class AccountController {

    private final UserAccountService accountService;
    private final OwnershipGuard ownershipGuard;

    public AccountController(UserAccountService accountService, OwnershipGuard ownershipGuard) {
        this.accountService = accountService;
        this.ownershipGuard = ownershipGuard;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a portfolio owner account")
    public ResponseEntity<ApiResponse<UserSummary>> register(@Valid @RequestBody RegisterRequest request) {
        UserSummary user = accountService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Account created. Check your email to verify it.", user));
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verify an email address with the token from the verification email")
    public ResponseEntity<ApiResponse<UserSummary>> verifyEmail(@Valid @RequestBody TokenRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Email verified.", accountService.verifyEmail(request.getToken())));
    }

    @PostMapping("/verify-email-code")
    @Operation(summary = "Verify an account with the six-digit code")
    public ResponseEntity<ApiResponse<UserSummary>> verifyEmailByCode(
            @Valid @RequestBody VerifyCodeRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Email verified.",
                accountService.verifyEmailByCode(request.getEmail(), request.getCode())));
    }

    @PostMapping("/resend-verification")
    @Operation(summary = "Request a new verification email")
    public ResponseEntity<ApiResponse<Map<String, Object>>> resendVerification(@Valid @RequestBody EmailRequest request) {
        // The code comes back only when the server is configured to expose it, which is how the
        // flow is usable without a mail provider. Otherwise it went out by e-mail.
        String code = accountService.resendVerificationCode(request.getEmail());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sent", true);
        if (code != null) {
            body.put("code", code);
        }
        return ResponseEntity.ok(ApiResponse.success(
                "If that address needs verification, a code is on its way.", body));
    }


    @PostMapping("/login")
    @Operation(summary = "Sign in as a portfolio owner")
    public ResponseEntity<ApiResponse<UserAuthResponse>> login(
            @Valid @RequestBody AccountLoginRequest request,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        return ResponseEntity.ok(ApiResponse.success("Signed in.", accountService.login(request, userAgent)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate a refresh token and issue a new access token")
    public ResponseEntity<ApiResponse<UserAuthResponse>> refresh(
            @Valid @RequestBody TokenRequest request,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        return ResponseEntity.ok(ApiResponse.success(
                accountService.refresh(request.getToken(), userAgent)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke this session's refresh token")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody TokenRequest request) {
        accountService.logout(request.getToken());
        return ResponseEntity.ok(ApiResponse.success("Signed out.", null));
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Revoke every session for the signed-in account")
    public ResponseEntity<ApiResponse<Void>> logoutAll() {
        accountService.logoutAll(ownershipGuard.requireUserId());
        return ResponseEntity.ok(ApiResponse.success("All sessions signed out.", null));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Start password recovery")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody EmailRequest request) {
        accountService.forgotPassword(request.getEmail());
        return ResponseEntity.ok(ApiResponse.success(
                "If an account exists for that address, a reset link has been sent.", null));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Set a new password using a reset token")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        accountService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.ok(ApiResponse.success("Password updated. Sign in again.", null));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change the password of the signed-in account")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        accountService.changePassword(ownershipGuard.requireUserId(),
                request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.ok(ApiResponse.success("Password updated. Sign in again.", null));
    }

    @GetMapping("/me")
    @Operation(summary = "The signed-in account")
    public ResponseEntity<ApiResponse<UserSummary>> me() {
        return ResponseEntity.ok(ApiResponse.success(accountService.currentUser(ownershipGuard.requireUserId())));
    }

    @DeleteMapping
    @Operation(summary = "Delete the signed-in account")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteAccount(
            @Valid @RequestBody ChangePasswordRequest request) {
        accountService.deleteAccount(ownershipGuard.requireUserId(), request.getCurrentPassword());
        return ResponseEntity.ok(ApiResponse.success("Account deleted.",
                Map.of("deleted", true)));
    }
}
