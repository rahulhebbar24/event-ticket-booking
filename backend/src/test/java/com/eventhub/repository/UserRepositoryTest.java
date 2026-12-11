package com.eventhub.repository;

import com.eventhub.model.User;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldRejectDuplicateEmailAtDatabaseLevel() {

        // Arrange
        User firstUser = new User(
                "First User",
                "duplicate@example.com",
                "test-password-hash-1"
        );

        userRepository.saveAndFlush(firstUser);

        User secondUser = new User(
                "Second User",
                "duplicate@example.com",
                "test-password-hash-2"
        );

        // Act and Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(secondUser)
        );
    }
}