
package com.eventhub.controller;

import com.eventhub.dto.RegistrationRequest;
import com.eventhub.dto.RegistrationResponse;
import com.eventhub.service.AuthService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegistrationResponse> register(
            @RequestBody RegistrationRequest request) {

        String registeredEmail = authService.register(
                request.name(),
                request.email(),
                request.password()
        );

        RegistrationResponse response =
                new RegistrationResponse(registeredEmail);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
