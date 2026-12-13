package com.eventhub.security;

import com.eventhub.model.Event;
import com.eventhub.model.Role;
import com.eventhub.model.User;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.UserRepository;
import com.eventhub.service.JwtService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
class TicketQuantityValidationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    private Long userId;
    private Long eventId;
    private String userToken;

    @BeforeEach
    void setUp() {

        User user = userRepository.saveAndFlush(
                new User(
                        "Test User",
                        UUID.randomUUID() + "@example.com",
                        passwordEncoder.encode("Password123")
                )
        );

        Event event = eventRepository.saveAndFlush(
                new Event(
                        "EVT-" + UUID.randomUUID(),
                        "Music Festival",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().plusDays(10),
                        new BigDecimal("500.00"),
                        100
                )
        );

        userId = user.getId();
        eventId = event.getId();

        userToken = jwtService.generateToken(
                user.getEmail(),
                Role.USER
        );

        entityManager.flush();
        entityManager.clear();
    }

    private String bookingUrl() {

        return "/api/events/" + eventId + "/book";
    }

    private void assertAvailableSeats(int expected) {

        entityManager.flush();
        entityManager.clear();

        Event event = eventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(
                expected,
                event.getSeatsAvailable()
        );
    }

    private void assertNoBookingCreated() {

        assertTrue(
                bookingRepository
                        .findByUserId(userId)
                        .isEmpty()
        );
    }

    private void assertRejectedBooking(
            String url,
            String requestBody
    ) throws Exception {

        mockMvc.perform(
                post(url)
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(
                                MediaType.APPLICATION_JSON
                        )
                        .content(requestBody)
        ).andExpect(status().isBadRequest());

        assertAvailableSeats(100);
        assertNoBookingCreated();
    }

    // Reject invalid quantities on assessment endpoint

    @ParameterizedTest
    @ValueSource(strings = {
            "2.5",
            "1.9",
            "0.5",
            "-1.5",
            "0",
            "-2",
            "null"
    })
    void shouldRejectInvalidTicketQuantities(
            String quantity
    ) throws Exception {

        String requestBody = """
                {
                    "tickets": %s
                }
                """.formatted(quantity);

        assertRejectedBooking(
                bookingUrl(),
                requestBody
        );
    }

    // Reject invalid quantities on existing endpoint

    @ParameterizedTest
    @ValueSource(strings = {
            "2.5",
            "1.9",
            "0.5",
            "-1.5",
            "0",
            "-2",
            "null"
    })
    void shouldRejectInvalidLegacyBookingQuantities(
            String quantity
    ) throws Exception {

        String requestBody = """
                {
                    "eventId": %d,
                    "quantity": %s
                }
                """.formatted(eventId, quantity);

        assertRejectedBooking(
                "/api/bookings",
                requestBody
        );
    }

    // Reject missing ticket quantity

    @Test
    void shouldRejectMissingTicketQuantity()
            throws Exception {

        assertRejectedBooking(
                bookingUrl(),
                "{}"
        );
    }

    // Reject missing quantity on existing endpoint

    @Test
    void shouldRejectMissingLegacyBookingQuantity()
            throws Exception {

        String requestBody = """
                {
                    "eventId": %d
                }
                """.formatted(eventId);

        assertRejectedBooking(
                "/api/bookings",
                requestBody
        );
    }

    // Accept valid whole-number quantities

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void shouldAcceptValidWholeNumberTickets(
            int quantity
    ) throws Exception {

        String requestBody = """
                {
                    "tickets": %d
                }
                """.formatted(quantity);

        mockMvc.perform(
                post(bookingUrl())
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(
                                MediaType.APPLICATION_JSON
                        )
                        .content(requestBody)
        )
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.quantity")
                                .value(quantity)
                )
                .andExpect(
                        jsonPath("$.status")
                                .value("CONFIRMED")
                );

        assertAvailableSeats(100 - quantity);

        assertEquals(
                1,
                bookingRepository
                        .findByUserId(userId)
                        .size()
        );
    }

    // Accept valid quantities on existing endpoint

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void shouldAcceptValidLegacyBookingQuantities(
            int quantity
    ) throws Exception {

        String requestBody = """
                {
                    "eventId": %d,
                    "quantity": %d
                }
                """.formatted(eventId, quantity);

        mockMvc.perform(
                post("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(
                                MediaType.APPLICATION_JSON
                        )
                        .content(requestBody)
        )
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.quantity")
                                .value(quantity)
                );

        assertAvailableSeats(100 - quantity);

        assertEquals(
                1,
                bookingRepository
                        .findByUserId(userId)
                        .size()
        );
    }
}