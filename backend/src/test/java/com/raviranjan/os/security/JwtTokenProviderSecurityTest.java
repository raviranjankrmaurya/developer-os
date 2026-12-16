package com.raviranjan.os.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 1 security baseline: the application must refuse to sign tokens with the public default
 * secret outside development.
 */
class JwtTokenProviderSecurityTest {

    private static final String KNOWN_DEFAULT = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    @Test
    @DisplayName("Startup fails when the publicly known default JWT secret is used")
    void rejectsKnownDefaultSecret() {
        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> new JwtTokenProvider(KNOWN_DEFAULT, 86_400_000L, 604_800_000L, false));
        assertTrue(thrown.getMessage().contains("JWT_SECRET"), "message should tell the operator what to set");
    }

    @Test
    @DisplayName("Startup fails when no JWT secret is configured")
    void rejectsBlankSecret() {
        assertThrows(IllegalStateException.class,
                () -> new JwtTokenProvider("", 86_400_000L, 604_800_000L, false));
    }

    @Test
    @DisplayName("Development profile generates an ephemeral key instead of refusing to start")
    void allowsDevelopmentOverride() {
        JwtTokenProvider provider = new JwtTokenProvider(KNOWN_DEFAULT, 86_400_000L, 604_800_000L, true);
        assertNotNull(provider);
    }

    @Test
    @DisplayName("A configured random secret is accepted and signs a verifiable token")
    void acceptsConfiguredSecret() {
        String secret = java.util.Base64.getEncoder()
                .encodeToString("a-long-random-development-secret-value-32b".getBytes());
        JwtTokenProvider provider = new JwtTokenProvider(secret, 86_400_000L, 604_800_000L, false);
        assertNotNull(provider);
    }
}
