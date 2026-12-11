
package com.eventhub.service;

import com.eventhub.exception.DuplicateEmailException;
import com.eventhub.model.User;
import com.eventhub.model.Role;
import com.eventhub.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;

class AuthServiceTest {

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
    void shouldRegisterUserWithValidDetails() {

        String registeredEmail = authService.register(
                "Test User",
                "test@example.com",
                "TestPassword123"
        );

        assertEquals("test@example.com", registeredEmail);
    }

    @Test
    void shouldSaveUserWhenRegistrationIsSuccessful() {

        // Act
        authService.register(
                "Test User",
                "test@example.com",
                "TestPassword123"
        );

        // Assert
        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals("Test User", savedUser.getName());
        assertEquals("test@example.com", savedUser.getEmail());
    }

    @Test
    void shouldHashPasswordBeforeSavingUser() {

        // Arrange
        String rawPassword = "TestPassword123";

        // Act
        authService.register(
                "Test User",
                "test@example.com",
                rawPassword
        );

        // Assert
        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertNotNull(
                savedUser.getPassword(),
                "Stored password hash must not be null"
        );

        assertNotEquals(rawPassword, savedUser.getPassword());

        assertTrue(passwordEncoder.matches(
                rawPassword,
                savedUser.getPassword()
        ));
    }

    @Test
    void shouldRejectRegistrationWhenEmailAlreadyExists() {

        // Arrange
        String email = "test@example.com";

        when(userRepository.existsByEmail(email))
                .thenReturn(true);

        // Act and Assert
        assertThrows(
                DuplicateEmailException.class,
                () -> authService.register(
                        "Test User",
                        email,
                        "TestPassword123"
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldAssignDefaultUserRoleDuringRegistration() {

        // Arrange
        String name = "Test User";
        String email = "test@example.com";
        String password = "TestPassword123";

        // Act
        authService.register(name, email, password);

        // Assert
        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals(Role.USER, savedUser.getRole());
    }

    // Registration input validation tests

    @Test
    void shouldRejectRegistrationWhenNameIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(
                        null,
                        "test@example.com",
                        "TestPassword123"
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectRegistrationWhenNameIsBlank() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(
                        "   ",
                        "test@example.com",
                        "TestPassword123"
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectRegistrationWhenEmailIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(
                        "Test User",
                        null,
                        "TestPassword123"
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectRegistrationWhenEmailIsBlank() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(
                        "Test User",
                        "   ",
                        "TestPassword123"
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectRegistrationWhenEmailFormatIsInvalid() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(
                        "Test User",
                        "invalid-email",
                        "TestPassword123"
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectRegistrationWhenPasswordIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(
                        "Test User",
                        "test@example.com",
                        null
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectRegistrationWhenPasswordIsBlank() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(
                        "Test User",
                        "test@example.com",
                        "        "
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectRegistrationWhenPasswordIsTooShort() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(
                        "Test User",
                        "test@example.com",
                        "Abc1234"
                )
        );

        verify(userRepository, never()).save(any(User.class));
    }
}
