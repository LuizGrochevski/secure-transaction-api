package com.grochevski.securetx.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(
                "test-secret-key-must-be-at-least-256-bits-long-for-hs256",
                900000L,
                604800000L
        );
    }

    @Test
    void generateAndValidateAccessToken() {
        String token = jwtService.generateAccessToken(1L, "user@test.com");
        assertTrue(jwtService.isValid(token));
        assertEquals("user@test.com", jwtService.extractEmail(token));
        assertEquals(1L, jwtService.extractUserId(token));
    }

    @Test
    void invalidTokenReturnsFalse() {
        assertFalse(jwtService.isValid("invalid.token.here"));
    }

    @Test
    void differentSecretsProduceDifferentTokens() {
        JwtService other = new JwtService(
                "another-secret-key-must-be-at-least-256-bits-long-xx",
                900000L, 604800000L);
        String token = jwtService.generateAccessToken(1L, "user@test.com");
        assertFalse(other.isValid(token));
    }

    @Test
    void onlyAccessTokenIsRecognizedAsAccess() {
        assertTrue(jwtService.isAccessToken(jwtService.generateAccessToken(1L, "user@test.com")));
        assertFalse(jwtService.isAccessToken(jwtService.generateRefreshToken(1L, "user@test.com")));
    }
}
