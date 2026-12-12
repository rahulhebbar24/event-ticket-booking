package com.eventhub.controller;

import com.eventhub.exception.DuplicateEmailException;
import com.eventhub.exception.GlobalExceptionHandler;
import com.eventhub.service.AuthService;
import com.eventhub.service.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

class AuthControllerTest {

    private MockMvc mockMvc;
    private AuthService authService;
    private JwtService jwtService;

    @BeforeEach
    void setUp() {

        authService = mock(AuthService.class);
        jwtService = mock(JwtService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new AuthController(authService, jwtService)
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldRegisterUserAndReturnCreatedStatus()
            throws Exception {

        when(authService.register(
                "Test User",
                "test@example.com",
                "TestPassword123"
        )).thenReturn("test@example.com");

        String requestBody = """
                {
                    "name": "Test User",
                    "email": "test@example.com",
                    "password": "TestPassword123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email")
                        .value("test@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(authService).register(
                "Test User",
                "test@example.com",
                "TestPassword123"
        );
    }

    @Test
    void shouldReturnConflictWhenEmailAlreadyExists()
            throws Exception {

        when(authService.register(
                "Test User",
                "test@example.com",
                "TestPassword123"
        )).thenThrow(DuplicateEmailException.class);

        String requestBody = """
                {
                    "name": "Test User",
                    "email": "test@example.com",
                    "password": "TestPassword123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnBadRequestWhenEmailIsInvalid()
            throws Exception {

        when(authService.register(
                "Test User",
                "invalid-email",
                "TestPassword123"
        )).thenThrow(new IllegalArgumentException(
                "Invalid email address"
        ));

        String requestBody = """
                {
                    "name": "Test User",
                    "email": "invalid-email",
                    "password": "TestPassword123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenNameIsBlank()
            throws Exception {

        when(authService.register(
                "",
                "test@example.com",
                "TestPassword123"
        )).thenThrow(new IllegalArgumentException(
                "Name must not be blank"
        ));

        String requestBody = """
                {
                    "name": "",
                    "email": "test@example.com",
                    "password": "TestPassword123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenPasswordIsInvalid()
            throws Exception {

        when(authService.register(
                "Test User",
                "test@example.com",
                "123"
        )).thenThrow(new IllegalArgumentException(
                "Invalid password"
        ));

        String requestBody = """
                {
                    "name": "Test User",
                    "email": "test@example.com",
                    "password": "123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }
}