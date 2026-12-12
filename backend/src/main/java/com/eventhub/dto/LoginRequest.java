package com.eventhub.dto;

public record LoginRequest(
        String email,
        String password
) {
}