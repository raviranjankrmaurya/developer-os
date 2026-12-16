package com.raviranjan.os.service;

import com.raviranjan.os.dto.user.*;

import java.util.UUID;

/** Registration, sign-in, session and account-lifecycle operations for portfolio owners. */
public interface UserAccountService {

    UserSummary register(RegisterRequest request);

    UserSummary verifyEmail(String token);

    void resendVerification(String email);

    /**
     * Verifies an account with the six-digit code from the e-mail, instead of the link.
     * Returns the same summary as the link flow.
     */
    UserSummary verifyEmailByCode(String email, String code);

    /**
     * Issues a fresh code and returns it only when the server is configured to expose it
     * ({@code app.auth.expose-tokens-in-response}). Otherwise null — the code went out by e-mail.
     */
    String resendVerificationCode(String email);

    UserAuthResponse login(AccountLoginRequest request, String userAgent);

    UserAuthResponse refresh(String refreshToken, String userAgent);

    void logout(String refreshToken);

    void logoutAll(UUID userId);

    void forgotPassword(String email);

    void resetPassword(String token, String newPassword);

    void changePassword(UUID userId, String currentPassword, String newPassword);

    void deleteAccount(UUID userId, String password);

    UserSummary currentUser(UUID userId);
}
