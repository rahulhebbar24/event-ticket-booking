
package com.eventhub.dto;

public record RegistrationRequest(
        String name,
        String email,
        String password
) {
}
