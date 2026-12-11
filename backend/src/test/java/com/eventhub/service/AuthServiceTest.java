package com.eventhub.service;

import com.eventhub.model.User;
import com.eventhub.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuthServiceTest {

    @Test
    void shouldRegisterUserWithValidDetails() {

        UserRepository userRepository =
                mock(UserRepository.class);

        AuthService authService =
                new AuthService(userRepository);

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

        AuthService authService =
                new AuthService(userRepository);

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
}