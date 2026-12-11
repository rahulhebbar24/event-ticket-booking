package com.eventhub.service;

import com.eventhub.repository.UserRepository;

public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String register(String name, String email, String password) {
        return email;
    }
}