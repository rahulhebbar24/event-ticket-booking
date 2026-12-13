package com.eventhub.security;

import com.eventhub.model.Role;
import com.eventhub.service.JwtService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(SecurityIntegrationTest.TestController.class)
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @RestController
    static class TestController {

        @GetMapping("/api/events/security-test")
        public String eventEndpoint() {
            return "Authenticated event access";
        }

        @GetMapping("/api/user/security-test")
        public String userEndpoint() {
            return "Authenticated access";
        }

        @GetMapping("/api/admin/security-test")
        public String adminEndpoint() {
            return "Admin access";
        }
    }

    // Protected event access

    @Test
    void shouldRejectEventAccessWithoutToken()
            throws Exception {

        mockMvc.perform(
                get("/api/events/security-test")
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowEventAccessWithValidToken()
            throws Exception {

        String token = jwtService.generateToken(
                "user@example.com",
                Role.USER
        );

        mockMvc.perform(
                get("/api/events/security-test")
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        ).andExpect(status().isOk());
    }

    // Protected user endpoints

    @Test
    void shouldRejectProtectedEndpointWithoutToken()
            throws Exception {

        mockMvc.perform(
                get("/api/user/security-test")
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowProtectedEndpointWithValidToken()
            throws Exception {

        String token = jwtService.generateToken(
                "user@example.com",
                Role.USER
        );

        mockMvc.perform(
                get("/api/user/security-test")
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        ).andExpect(status().isOk());
    }

    @Test
    void shouldRejectProtectedEndpointWithInvalidToken()
            throws Exception {

        mockMvc.perform(
                get("/api/user/security-test")
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
        ).andExpect(status().isUnauthorized());
    }

    // Admin endpoint security

    @Test
    void shouldRejectAdminEndpointWithoutToken()
            throws Exception {

        mockMvc.perform(
                get("/api/admin/security-test")
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAdminEndpointForNormalUser()
            throws Exception {

        String token = jwtService.generateToken(
                "user@example.com",
                Role.USER
        );

        mockMvc.perform(
                get("/api/admin/security-test")
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        ).andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminEndpointForAdminUser()
            throws Exception {

        String token = jwtService.generateToken(
                "admin@example.com",
                Role.ADMIN
        );

        mockMvc.perform(
                get("/api/admin/security-test")
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        ).andExpect(status().isOk());
    }

    // Public authentication endpoints

    @Test
    void shouldAllowRegistrationRequestWithoutToken()
            throws Exception {

        mockMvc.perform(
                post("/api/auth/register")
                        .contentType("application/json")
                        .content("{}")
        ).andExpect(status().isBadRequest());
    }

    @Test
    void shouldAllowLoginRequestWithoutToken()
            throws Exception {

        mockMvc.perform(
                post("/api/auth/login")
                        .contentType("application/json")
                        .content("{}")
        ).andExpect(status().isBadRequest());
    }
}