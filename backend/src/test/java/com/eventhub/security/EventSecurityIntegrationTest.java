package com.eventhub.security;

import com.eventhub.model.Event;
import com.eventhub.model.Role;
import com.eventhub.repository.EventRepository;
import com.eventhub.service.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EventSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EventRepository eventRepository;

    private String userToken;
    private String adminToken;
    private String requestBody;
    private Long eventId;

    @BeforeEach
    void setUp() {

        userToken = jwtService.generateToken(
                "user@example.com",
                Role.USER
        );

        adminToken = jwtService.generateToken(
                "admin@example.com",
                Role.ADMIN
        );

        LocalDateTime eventDateTime =
                LocalDateTime.now()
                        .plusDays(10)
                        .withNano(0);

        Event event = new Event(
                "EVT-" + UUID.randomUUID(),
                "Music Festival",
                "Bengaluru",
                "Music",
                eventDateTime,
                new BigDecimal("500.00"),
                100
        );

        eventId = eventRepository
                .saveAndFlush(event)
                .getId();

        requestBody = """
                {
                    "eventCode": "%s",
                    "name": "Technology Conference",
                    "venue": "Bengaluru",
                    "category": "Technology",
                    "eventDateTime": "%s",
                    "ticketPrice": 750.00,
                    "seatsAvailable": 200
                }
                """.formatted(
                        "EVT-" + UUID.randomUUID(),
                        eventDateTime
                );
    }

    // Protected event browsing

    @Test
    void shouldRejectGuestFromViewingAllEvents()
            throws Exception {

        mockMvc.perform(
                get("/api/events")
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectGuestFromViewingEventById()
            throws Exception {

        mockMvc.perform(
                get("/api/events/" + eventId)
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectGuestFromSearchingEvents()
            throws Exception {

        mockMvc.perform(
                get("/api/events/search")
                        .param("name", "Music")
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowAuthenticatedUserToViewAllEvents()
            throws Exception {

        mockMvc.perform(
                get("/api/events")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isOk());
    }

    @Test
    void shouldAllowAuthenticatedUserToViewEventById()
            throws Exception {

        mockMvc.perform(
                get("/api/events/" + eventId)
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(eventId));
    }

    @Test
    void shouldAllowAuthenticatedUserToSearchEvents()
            throws Exception {

        mockMvc.perform(
                get("/api/events/search")
                        .param("name", "Music Festival")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void shouldAllowAdminToViewAllEvents()
            throws Exception {

        mockMvc.perform(
                get("/api/events")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
        ).andExpect(status().isOk());
    }

    // Event creation security

    @Test
    void shouldRejectEventCreationWithoutToken()
            throws Exception {

        mockMvc.perform(
                post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectEventCreationForNormalUser()
            throws Exception {

        mockMvc.perform(
                post("/api/events")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        ).andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowEventCreationForAdmin()
            throws Exception {

        mockMvc.perform(
                post("/api/events")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name")
                        .value("Technology Conference"));
    }

    // Event update security

    @Test
    void shouldRejectEventUpdateWithoutToken()
            throws Exception {

        mockMvc.perform(
                put("/api/events/" + eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectEventUpdateForNormalUser()
            throws Exception {

        mockMvc.perform(
                put("/api/events/" + eventId)
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        ).andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowEventUpdateForAdmin()
            throws Exception {

        mockMvc.perform(
                put("/api/events/" + eventId)
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Technology Conference"));
    }

    // Event deletion security

    @Test
    void shouldRejectEventDeletionWithoutToken()
            throws Exception {

        mockMvc.perform(
                delete("/api/events/" + eventId)
        ).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectEventDeletionForNormalUser()
            throws Exception {

        mockMvc.perform(
                delete("/api/events/" + eventId)
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowEventDeletionForAdmin()
            throws Exception {

        mockMvc.perform(
                delete("/api/events/" + eventId)
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
        ).andExpect(status().isNoContent());
    }

    // Invalid JWT security

    @Test
    void shouldRejectEventCreationWithInvalidToken()
            throws Exception {

        mockMvc.perform(
                post("/api/events")
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        ).andExpect(status().isUnauthorized());
    }
}