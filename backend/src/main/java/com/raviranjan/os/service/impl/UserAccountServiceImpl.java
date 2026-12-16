package com.raviranjan.os.service.impl;

import com.raviranjan.os.domain.entity.*;
import com.raviranjan.os.domain.enums.UserStatus;
import com.raviranjan.os.dto.user.*;
import com.raviranjan.os.exception.BadRequestException;
import com.raviranjan.os.exception.UnauthorizedException;
import com.raviranjan.os.repository.*;
import com.raviranjan.os.security.AppUserPrincipal;
import com.raviranjan.os.security.JwtTokenProvider;
import com.raviranjan.os.service.EmailSender;
import com.raviranjan.os.service.UserAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class UserAccountServiceImpl implements UserAccountService {

    private static final Logger log = LoggerFactory.getLogger(UserAccountServiceImpl.class);

    private static final Duration VERIFICATION_TTL = Duration.ofHours(24);
    private static final Duration RESET_TTL = Duration.ofHours(1);
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final Duration LOCKOUT = Duration.ofMinutes(15);

    /** Short list of passwords that must never be accepted, independent of length. */
    private static final Set<String> BLOCKED_PASSWORDS = Set.of(
            "password12", "password123", "password1234", "12345678910", "qwertyuiop1",
            "letmein1234", "admin123456", "welcome1234", "changeme123", "iloveyou123");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final EmailVerificationTokenRepository verificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final EmailSender emailSender;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.auth.expose-tokens-in-response:false}")
    private boolean exposeTokensInResponse;

    @Value("${app.auth.public-base-url:http://localhost:3000}")
    private String publicBaseUrl;

    @Value("${app.jwt.expiration-ms:86400000}")
    private long accessTokenTtlMs;

    @Value("${app.jwt.refresh-expiration-ms:604800000}")
    private long refreshTokenTtlMs;

    public UserAccountServiceImpl(UserRepository userRepository,
                                  RoleRepository roleRepository,
                                  EmailVerificationTokenRepository verificationTokenRepository,
                                  PasswordResetTokenRepository passwordResetTokenRepository,
                                  RefreshTokenRepository refreshTokenRepository,
                                  PasswordEncoder passwordEncoder,
                                  JwtTokenProvider tokenProvider,
                                  EmailSender emailSender) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.verificationTokenRepository = verificationTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.emailSender = emailSender;
    }

    // ------------------------------------------------------------------ registration

    @Override
    @Transactional
    public UserSummary register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        String username = normalizeUsername(request.getUsername());
        validatePassword(request.getPassword());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("An account with this email already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new BadRequestException("This username is already taken");
        }

        User user = new User();
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setDisplayName(blankToNull(request.getDisplayName()));
        user.setStatus(UserStatus.PENDING_VERIFICATION);
        user.setRoles(new HashSet<>(Set.of(userRole())));
        user = userRepository.save(user);

        issueVerificationToken(user);
        log.info("Registered user {} ({})", user.getId(), username);
        return UserSummary.from(user);
    }

    @Override
    @Transactional
    public UserSummary verifyEmail(String token) {
        String hash = hashToken(token);
        EmailVerificationToken record = verificationTokenRepository.findByTokenHashAndUsedAtIsNull(hash)
                .orElseThrow(() -> new BadRequestException("This verification link is invalid or has already been used"));
        if (record.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("This verification link has expired. Request a new one.");
        }
        User user = userRepository.findById(record.getUserId())
                .orElseThrow(() -> new BadRequestException("This verification link is no longer valid"));

        record.setUsedAt(Instant.now());
        verificationTokenRepository.save(record);

        user.setEmailVerifiedAt(Instant.now());
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            user.setStatus(UserStatus.ACTIVE);
        }
        return UserSummary.from(userRepository.save(user));
    }

    /**
     * {@code noRollbackFor} matters here: a wrong code throws, and a plain @Transactional method
     * would roll back the attempt counter with it — so the counter would never move and five wrong
     * guesses would cost nothing.
     */
    @Override
    @Transactional(noRollbackFor = BadRequestException.class)
    public UserSummary verifyEmailByCode(String email, String code) {
        String clean = code == null ? "" : code.trim();
        if (!clean.matches("\\d{6}")) {
            throw new BadRequestException("Enter the six-digit code from the e-mail");
        }
        User user = userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(normalizeEmail(email))
                .orElseThrow(() -> new BadRequestException("That code is not valid"));

        EmailVerificationToken record = verificationTokenRepository
                .findFirstByUserIdAndUsedAtIsNullOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new BadRequestException("That code is not valid. Request a new one."));

        if (record.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("That code has expired. Request a new one.");
        }

        if (!record.getTokenHash().equals(hashToken(clean))) {
            int attempts = record.getAttempts() + 1;
            record.setAttempts(attempts);
            if (attempts >= MAX_CODE_ATTEMPTS) {
                // Burn the token: a six-digit secret must not survive repeated guessing.
                record.setUsedAt(Instant.now());
                verificationTokenRepository.save(record);
                throw new BadRequestException("Too many wrong codes. Request a new one.");
            }
            verificationTokenRepository.save(record);
            throw new BadRequestException("That code is not correct");
        }

        record.setUsedAt(Instant.now());
        verificationTokenRepository.save(record);

        user.setEmailVerifiedAt(Instant.now());
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            user.setStatus(UserStatus.ACTIVE);
        }
        return UserSummary.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public String resendVerificationCode(String email) {
        return userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(normalizeEmail(email))
                .filter(u -> u.getEmailVerifiedAt() == null)
                .map(this::issueVerificationToken)
                .filter(code -> exposeTokensInResponse)
                .orElse(null);
        // Null when the address is unknown or already verified: the endpoint must not reveal which.
    }

    @Override
    @Transactional
    public void resendVerification(String email) {
        userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(normalizeEmail(email))
                .filter(u -> u.getEmailVerifiedAt() == null)
                .ifPresent(this::issueVerificationToken);
        // No error when the address is unknown: the endpoint must not reveal account existence.
    }

    // ------------------------------------------------------------------ sign-in

    @Override
    @Transactional
    public UserAuthResponse login(AccountLoginRequest request, String userAgent) {
        String identifier = request.getIdentifier() == null ? "" : request.getIdentifier().trim();
        User user = userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(identifier.toLowerCase(Locale.ROOT))
                .or(() -> userRepository.findByUsernameIgnoreCaseAndDeletedAtIsNull(identifier))
                .orElse(null);

        if (user == null) {
            // Constant-ish work whether or not the account exists.
            passwordEncoder.matches(request.getPassword(), "$2a$12$0000000000000000000000000000000000000000000000000000a");
            throw new UnauthorizedException("Invalid credentials");
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw new UnauthorizedException("Too many failed attempts. Try again later.");
        }
        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw new UnauthorizedException("This account is suspended");
        }
        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            throw new UnauthorizedException("Verify your email address before signing in");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            recordFailedLogin(user);
            throw new UnauthorizedException("Invalid credentials");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        return issueSession(user, userAgent);
    }

    /**
     * {@code noRollbackFor} matters here: when a rotated token is replayed the session family is
     * revoked and an UnauthorizedException is thrown. Without it the rollback would undo the
     * revocation, which is exactly the case the revocation exists for.
     */
    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public UserAuthResponse refresh(String refreshToken, String userAgent) {
        String hash = hashToken(refreshToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (stored.getRevokedAt() != null) {
            // A rotated token presented again means the token leaked: drop every session.
            refreshTokenRepository.revokeAllForUser(stored.getUserId(), Instant.now());
            throw new UnauthorizedException("Refresh token already used. All sessions have been signed out.");
        }
        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh token expired");
        }
        User user = userRepository.findByIdAndDeletedAtIsNull(stored.getUserId())
                .filter(User::isActive)
                .orElseThrow(() -> new UnauthorizedException("Account is not active"));

        UserAuthResponse response = issueSession(user, userAgent);
        stored.setRevokedAt(Instant.now());
        stored.setReplacedByHash(hashToken(response.getRefreshToken()));
        refreshTokenRepository.save(stored);
        return response;
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByTokenHash(hashToken(refreshToken)).ifPresent(t -> {
            if (t.getRevokedAt() == null) {
                t.setRevokedAt(Instant.now());
                refreshTokenRepository.save(t);
            }
        });
    }

    @Override
    @Transactional
    public void logoutAll(UUID userId) {
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
    }

    // ------------------------------------------------------------------ recovery

    @Override
    @Transactional
    public void forgotPassword(String email) {
        userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(normalizeEmail(email))
                .filter(u -> u.getStatus() != UserStatus.DELETED)
                .ifPresent(user -> {
                    String raw = randomToken();
                    PasswordResetToken token = new PasswordResetToken();
                    token.setUserId(user.getId());
                    token.setTokenHash(hashToken(raw));
                    token.setExpiresAt(Instant.now().plus(RESET_TTL));
                    passwordResetTokenRepository.save(token);
                    emailSender.send(user.getEmail(), "Reset your Raviranjan.OS password",
                            "Open this link within one hour to choose a new password:\n"
                                    + publicBaseUrl + "/reset-password?token=" + raw);
                });
    }

    @Override
    @Transactional
    public void resetPassword(String token, String newPassword) {
        validatePassword(newPassword);
        PasswordResetToken record = passwordResetTokenRepository.findByTokenHashAndUsedAtIsNull(hashToken(token))
                .orElseThrow(() -> new BadRequestException("This reset link is invalid or has already been used"));
        if (record.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("This reset link has expired");
        }
        User user = userRepository.findByIdAndDeletedAtIsNull(record.getUserId())
                .orElseThrow(() -> new BadRequestException("This reset link is no longer valid"));

        record.setUsedAt(Instant.now());
        passwordResetTokenRepository.save(record);

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        // A password change invalidates every existing session.
        refreshTokenRepository.revokeAllForUser(user.getId(), Instant.now());
    }

    @Override
    @Transactional
    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new UnauthorizedException("Account not found"));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        validatePassword(newPassword);
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new BadRequestException("The new password must differ from the current one");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
    }

    @Override
    @Transactional
    public void deleteAccount(UUID userId, String password) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new UnauthorizedException("Account not found"));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BadRequestException("Password is incorrect");
        }
        user.setStatus(UserStatus.DELETED);
        user.setDeletedAt(Instant.now());
        // Free the username and e-mail for reuse without destroying the record.
        user.setUsername(user.getUsername() + "#deleted-" + user.getId());
        user.setEmail(user.getEmail() + "#deleted-" + user.getId());
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());
    }

    @Override
    @Transactional(readOnly = true)
    public UserSummary currentUser(UUID userId) {
        User user = userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new UnauthorizedException("Account not found"));
        return UserSummary.from(user);
    }

    // ------------------------------------------------------------------ internals

    private UserAuthResponse issueSession(User user, String userAgent) {
        AppUserPrincipal principal = AppUserPrincipal.create(user);
        String accessToken = tokenProvider.generateUserAccessToken(principal);

        String rawRefresh = randomToken();
        RefreshToken refresh = new RefreshToken();
        refresh.setUserId(user.getId());
        refresh.setTokenHash(hashToken(rawRefresh));
        refresh.setExpiresAt(Instant.now().plusMillis(refreshTokenTtlMs));
        refresh.setUserAgent(truncate(userAgent, 300));
        refreshTokenRepository.save(refresh);

        return new UserAuthResponse(accessToken, rawRefresh, accessTokenTtlMs / 1000, UserSummary.from(user));
    }

    private String issueVerificationToken(User user) {
        verificationTokenRepository.deleteByUserId(user.getId());
        // Six digits, so the same secret can be typed into the verify screen or opened from the
        // e-mail link. Guessing is capped by MAX_CODE_ATTEMPTS in verifyEmailByCode.
        String raw = String.format("%06d", secureRandom.nextInt(1_000_000));
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUserId(user.getId());
        token.setTokenHash(hashToken(raw));
        token.setExpiresAt(Instant.now().plus(VERIFICATION_TTL));
        verificationTokenRepository.save(token);
        emailSender.send(user.getEmail(), "Verify your Raviranjan.OS email",
                "Your verification code is " + raw + " (valid for 24 hours).\n"
                        + "Or open this link to activate your account:\n"
                        + publicBaseUrl + "/verify-email?token=" + raw);
        if (exposeTokensInResponse) {
            log.warn("[dev] verification code for {} is {}", user.getEmail(), raw);
        }
        return raw;
    }

    private void recordFailedLogin(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            user.setLockedUntil(Instant.now().plus(LOCKOUT));
            user.setFailedLoginAttempts(0);
        }
        userRepository.save(user);
    }

    private Role userRole() {
        return roleRepository.findByName("ROLE_USER").orElseGet(() -> {
            Role role = new Role();
            role.setName("ROLE_USER");
            role.setDescription("Portfolio owner: manages their own portfolio only");
            return roleRepository.save(role);
        });
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 10) {
            throw new BadRequestException("Password must be at least 10 characters");
        }
        if (BLOCKED_PASSWORDS.contains(password.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("This password is too common. Choose another.");
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest((token == null ? "" : token).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : hashed) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    private String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
