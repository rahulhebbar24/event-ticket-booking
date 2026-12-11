package com.eventhub.service;

import com.eventhub.exception.DuplicateEmailException;
import com.eventhub.model.User;
import com.eventhub.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public String register(
            String name,
            String email,
            String password
    ) {

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(
                    "Email is already registered"
            );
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
}