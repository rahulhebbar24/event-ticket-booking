package com.eventhub.service;

import com.eventhub.model.User;
import com.eventhub.repository.UserRepository;

public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String register(String name, String email, String password) {

        User user = new User(name, email);

        userRepository.save(user);

        return email;
    }
}