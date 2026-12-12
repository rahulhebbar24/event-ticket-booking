package com.eventhub.dto;

import com.eventhub.model.Role;

public record LoginResponse(
        String email,
        Role role,
        String token
) {
}