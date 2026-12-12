package com.eventhub.service;

import com.eventhub.exception.InvalidCredentialsException;
import com.eventhub.model.User;
import com.eventhub.model.Role;
import com.eventhub.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthLoginServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {

        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();

        authService = new AuthService(
                userRepository,
                passwordEncoder
        );
    }

    @Test
    void shouldLoginWithValidCredentials() {

        String email = "test@example.com";
        String password = "TestPassword123";

        User user = new User(
                "Test User",
                email,
                passwordEncoder.encode(password)
        );

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        User authenticatedUser =
                authService.login(email, password);

        assertNotNull(authenticatedUser);
        assertEquals(email, authenticatedUser.getEmail());
        assertEquals(Role.USER, authenticatedUser.getRole());
    }

    @Test
    void shouldRejectLoginWhenEmailDoesNotExist() {

        String email = "unknown@example.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(
                        email,
                        "TestPassword123"
                )
        );
    }

    @Test
    void shouldRejectLoginWhenPasswordIsIncorrect() {

        String email = "test@example.com";

        User user = new User(
                "Test User",
                email,
                passwordEncoder.encode("TestPassword123")
        );

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(
                        email,
                        "WrongPassword123"
                )
        );
    }

    @Test
    void shouldRejectLoginWhenEmailIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(
                        null,
                        "TestPassword123"
                )
        );
    }

    @Test
    void shouldRejectLoginWhenEmailIsBlank() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(
                        "   ",
                        "TestPassword123"
                )
        );
    }

    @Test
    void shouldRejectLoginWhenPasswordIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(
                        "test@example.com",
                        null
                )
        );
    }

    @Test
    void shouldRejectLoginWhenPasswordIsBlank() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(
                        "test@example.com",
                        "   "
                )
        );
    }
}