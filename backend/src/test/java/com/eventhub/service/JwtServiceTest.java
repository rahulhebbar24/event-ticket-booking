package com.eventhub.service;

import com.eventhub.model.Role;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Base64;
import java.nio.charset.StandardCharsets;

class JwtServiceTest {

    private JwtService jwtService;

    private static final String TEST_SECRET =
            Base64.getEncoder().encodeToString(
                    "eventhub-test-secret-key-1234567890"
                            .getBytes(StandardCharsets.UTF_8)
            );

    @BeforeEach
    void setUp() {

        jwtService = new JwtService(
                TEST_SECRET,
                3600000L
        );
    }

    @Test
    void shouldGenerateJwtToken() {

        String token = jwtService.generateToken(
                "test@example.com",
                Role.USER
        );

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void shouldExtractEmailFromToken() {

        String token = jwtService.generateToken(
                "test@example.com",
                Role.USER
        );

        assertEquals(
                "test@example.com",
                jwtService.extractEmail(token)
        );
    }

    @Test
    void shouldExtractRoleFromToken() {

        String token = jwtService.generateToken(
                "test@example.com",
                Role.USER
        );

        assertEquals(
                Role.USER,
                jwtService.extractRole(token)
        );
    }

    @Test
    void shouldValidateValidToken() {

        String token = jwtService.generateToken(
                "test@example.com",
                Role.USER
        );

        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void shouldRejectInvalidToken() {

        assertFalse(
                jwtService.isTokenValid("invalid-token")
        );
    }

    @Test
    void shouldRejectExpiredToken() {

        JwtService expiredJwtService = new JwtService(
                TEST_SECRET,
                -60000L
        );

        String token = expiredJwtService.generateToken(
                "test@example.com",
                Role.USER
        );

        assertFalse(jwtService.isTokenValid(token));
    }

    @Test
    void shouldRejectTokenSignedWithDifferentSecret() {

        String differentSecret =
                Base64.getEncoder().encodeToString(
                        "another-test-secret-key-9876543210"
                                .getBytes(StandardCharsets.UTF_8)
                );

        JwtService differentJwtService = new JwtService(
                differentSecret,
                3600000L
        );

        String token = differentJwtService.generateToken(
                "test@example.com",
                Role.USER
        );

        assertFalse(jwtService.isTokenValid(token));
    }
}