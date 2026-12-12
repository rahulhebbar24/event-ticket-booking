package com.eventhub.service;

import com.eventhub.exception.DuplicateEmailException;
import com.eventhub.exception.InvalidCredentialsException;
import com.eventhub.model.User;
import com.eventhub.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // User Registration
    public String register(
            String name,
            String email,
            String password
    ) {

        validateRegistrationDetails(name, email, password);

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }

        String hashedPassword = passwordEncoder.encode(password);

        User user = new User(
                name,
                email,
                hashedPassword
        );

        userRepository.save(user);

        return email;
    }

    // User Login
    public User login(String email, String password) {

        validateLoginDetails(email, password);

        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(
                password,
                user.getPassword()
        )) {
            throw new InvalidCredentialsException();
        }

        return user;
    }

    // Registration Validation
    private void validateRegistrationDetails(
            String name,
            String email,
            String password
    ) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Name must not be blank"
            );
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email must not be blank"
            );
        }

        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException(
                    "Invalid email format"
            );
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password must not be blank"
            );
        }

        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters"
            );
        }
    }

    // Login Validation
    private void validateLoginDetails(
            String email,
            String password
    ) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email must not be blank"
            );
        }

        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException(
                    "Invalid email format"
            );
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password must not be blank"
            );
        }
    }
}