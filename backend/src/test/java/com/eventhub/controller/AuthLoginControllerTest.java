package com.eventhub.controller;

import com.eventhub.exception.GlobalExceptionHandler;
import com.eventhub.exception.InvalidCredentialsException;
import com.eventhub.model.Role;
import com.eventhub.model.User;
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

class AuthLoginControllerTest {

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
    void shouldLoginSuccessfullyAndReturnToken() throws Exception {

        // Arrange
        User user = mock(User.class);

        when(user.getEmail())
                .thenReturn("test@example.com");

        when(user.getRole())
                .thenReturn(Role.USER);

        when(authService.login(
                "test@example.com",
                "TestPassword123"
        )).thenReturn(user);

        when(jwtService.generateToken(
                "test@example.com",
                Role.USER
        )).thenReturn("mock-jwt-token");

        String requestBody = """
                {
                    "email": "test@example.com",
                    "password": "TestPassword123"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email")
                        .value("test@example.com"))
                .andExpect(jsonPath("$.role")
                        .value("USER"))
                .andExpect(jsonPath("$.token")
                        .value("mock-jwt-token"))
                .andExpect(jsonPath("$.password")
                        .doesNotExist());

        verify(authService).login(
                "test@example.com",
                "TestPassword123"
        );

        verify(jwtService).generateToken(
                "test@example.com",
                Role.USER
        );
    }

    @Test
    void shouldReturnUnauthorizedWhenPasswordIsIncorrect()
            throws Exception {

        // Arrange
        when(authService.login(
                "test@example.com",
                "WrongPassword"
        )).thenThrow(new InvalidCredentialsException());

        String requestBody = """
                {
                    "email": "test@example.com",
                    "password": "WrongPassword"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnUnauthorizedWhenEmailDoesNotExist()
            throws Exception {

        // Arrange
        when(authService.login(
                "unknown@example.com",
                "TestPassword123"
        )).thenThrow(new InvalidCredentialsException());

        String requestBody = """
                {
                    "email": "unknown@example.com",
                    "password": "TestPassword123"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnBadRequestWhenEmailIsInvalid()
            throws Exception {

        // Arrange
        when(authService.login(
                "invalid-email",
                "TestPassword123"
        )).thenThrow(new IllegalArgumentException(
                "Invalid email format"
        ));

        String requestBody = """
                {
                    "email": "invalid-email",
                    "password": "TestPassword123"
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenPasswordIsBlank()
            throws Exception {

        // Arrange
        when(authService.login(
                "test@example.com",
                ""
        )).thenThrow(new IllegalArgumentException(
                "Password must not be blank"
        ));

        String requestBody = """
                {
                    "email": "test@example.com",
                    "password": ""
                }
                """;

        // Act and Assert
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }
}