package com.raviranjan.os.service;

import com.raviranjan.os.dto.user.*;

import java.util.UUID;

/** Registration, sign-in, session and account-lifecycle operations for portfolio owners. */
public interface UserAccountService {

    UserSummary register(RegisterRequest request);

    UserSummary verifyEmail(String token);

    void resendVerification(String email);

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
