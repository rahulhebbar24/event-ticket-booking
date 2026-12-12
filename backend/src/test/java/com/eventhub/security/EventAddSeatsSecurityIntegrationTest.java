package com.eventhub.security;

import com.eventhub.model.Event;
import com.eventhub.model.Role;
import com.eventhub.repository.EventRepository;
import com.eventhub.service.JwtService;

import jakarta.persistence.EntityManager;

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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EventAddSeatsSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EntityManager entityManager;

    private String userToken;
    private String adminToken;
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

        Event event = new Event(
                "EVT-" + UUID.randomUUID(),
                "Music Festival",
                "Bengaluru",
                "Music",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("500.00"),
                100
        );

        eventId = eventRepository
                .saveAndFlush(event)
                .getId();

        entityManager.clear();
    }

    // Test 1: Allow admin to add seats
    @Test
    void shouldAllowAdminToAddSeats()
            throws Exception {

        mockMvc.perform(
                post("/api/events/" + eventId + "/add-seats")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 50
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.seatsAvailable")
                                .value(150)
                );
    }

    // Test 2: Prevent normal users from adding seats
    @Test
    void shouldRejectNormalUserFromAddingSeats()
            throws Exception {

        mockMvc.perform(
                post("/api/events/" + eventId + "/add-seats")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 50
                                }
                                """)
        ).andExpect(status().isForbidden());

        assertAvailableSeats(100);
    }

    // Test 3: Reject unauthenticated requests
    @Test
    void shouldRejectRequestWithoutToken()
            throws Exception {

        mockMvc.perform(
                post("/api/events/" + eventId + "/add-seats")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 50
                                }
                                """)
        ).andExpect(status().isUnauthorized());

        assertAvailableSeats(100);
    }

    // Test 4: Reject invalid JWT
    @Test
    void shouldRejectInvalidToken()
            throws Exception {

        mockMvc.perform(
                post("/api/events/" + eventId + "/add-seats")
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 50
                                }
                                """)
        ).andExpect(status().isUnauthorized());

        assertAvailableSeats(100);
    }

    // Test 5: Verify database seat update
    @Test
    void shouldPersistUpdatedSeats()
            throws Exception {

        mockMvc.perform(
                post("/api/events/" + eventId + "/add-seats")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 50
                                }
                                """)
        ).andExpect(status().isOk());

        assertAvailableSeats(150);
    }

    // Test 6: Reject invalid seat quantity
    @Test
    void shouldRejectInvalidSeatQuantity()
            throws Exception {

        mockMvc.perform(
                post("/api/events/" + eventId + "/add-seats")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": -10
                                }
                                """)
        ).andExpect(status().isBadRequest());

        assertAvailableSeats(100);
    }

    // Test 7: Reject nonexistent event
    @Test
    void shouldRejectNonExistingEvent()
            throws Exception {

        mockMvc.perform(
                post("/api/events/" + Long.MAX_VALUE + "/add-seats")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 50
                                }
                                """)
        ).andExpect(status().isNotFound());
    }

    // Test 8: Reject integer overflow
    @Test
    void shouldRejectSeatCountOverflow()
            throws Exception {

        mockMvc.perform(
                post("/api/events/" + eventId + "/add-seats")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "seats": 2147483647
                                }
                                """)
        ).andExpect(status().isBadRequest());

        assertAvailableSeats(100);
    }

    // Helper method to verify database state
    private void assertAvailableSeats(int expectedSeats) {

        entityManager.flush();
        entityManager.clear();

        Event updatedEvent = eventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(
                expectedSeats,
                updatedEvent.getSeatsAvailable()
        );
    }
}