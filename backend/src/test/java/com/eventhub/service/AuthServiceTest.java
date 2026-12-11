package com.eventhub.service;

import com.eventhub.model.User;
import com.eventhub.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuthServiceTest {

    @Test
    void shouldRegisterUserWithValidDetails() {

        UserRepository userRepository =
                mock(UserRepository.class);

        PasswordEncoder passwordEncoder =
                new BCryptPasswordEncoder();

        AuthService authService =
                new AuthService(userRepository, passwordEncoder);

        String registeredEmail = authService.register(
                "Test User",
                "test@example.com",
                "TestPassword123"
        );

        assertEquals("test@example.com", registeredEmail);
    }

    @Test
    void shouldSaveUserWhenRegistrationIsSuccessful() {

        // Arrange
        UserRepository userRepository =
                mock(UserRepository.class);

        PasswordEncoder passwordEncoder =
                new BCryptPasswordEncoder();

        AuthService authService =
                new AuthService(userRepository, passwordEncoder);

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
        UserRepository userRepository =
                mock(UserRepository.class);

        PasswordEncoder passwordEncoder =
                new BCryptPasswordEncoder();

        AuthService authService =
                new AuthService(userRepository, passwordEncoder);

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
}