package com.eventhub.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthServiceTest {

    @Test
    void shouldRegisterUserWithValidDetails() {

        AuthService authService = new AuthService();

        String registeredEmail = authService.register(
                "Test User",
                "test@example.com",
                "TestPassword123"
        );

        assertEquals("test@example.com", registeredEmail);
    }
}