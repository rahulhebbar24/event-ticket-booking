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
class ApiErrorResponseIntegrationTest {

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

    private void assertNoBookingChanges() {

        entityManager.flush();
        entityManager.clear();

        Event event = eventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(100, event.getSeatsAvailable());

        assertTrue(
                bookingRepository
                        .findByUserId(userId)
                        .isEmpty()
        );
    }

    private void assertErrorResponse(
            String url,
            String requestBody,
            String expectedMessage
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
        )
                .andExpect(status().isBadRequest())
                .andExpect(
                        content().contentTypeCompatibleWith(
                                MediaType.APPLICATION_JSON
                        )
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(expectedMessage)
                );

        assertNoBookingChanges();
    }

    // Reject invalid JSON values with a clear message

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"tickets\": 2.5}",
            "{\"tickets\": \"abc\"}",
            "{\"tickets\": [2]}",
            "{\"tickets\": {\"value\": 2}}",
            "{\"tickets\": 2"
    })
    void shouldReturnClearInvalidJsonMessage(
            String requestBody
    ) throws Exception {

        assertErrorResponse(
                bookingUrl(),
                requestBody,
                "Invalid request body. Check JSON format and field types."
        );
    }

    // Reject empty request body

    @Test
    void shouldReturnClearErrorForEmptyRequestBody()
            throws Exception {

        assertErrorResponse(
                bookingUrl(),
                "",
                "Invalid request body. Check JSON format and field types."
        );
    }

    // Reject decimal quantities on existing endpoint

    @Test
    void shouldReturnClearErrorForLegacyDecimalQuantity()
            throws Exception {

        String requestBody = """
                {
                    "eventId": %d,
                    "quantity": 2.5
                }
                """.formatted(eventId);

        assertErrorResponse(
                "/api/bookings",
                requestBody,
                "Invalid request body. Check JSON format and field types."
        );
    }

    // Verify meaningful business validation messages

    @Test
    void shouldReturnClearErrorForZeroTickets()
            throws Exception {

        assertErrorResponse(
                bookingUrl(),
                "{\"tickets\": 0}",
                "Ticket quantity must be positive"
        );
    }

    @Test
    void shouldReturnClearErrorForNegativeTickets()
            throws Exception {

        assertErrorResponse(
                bookingUrl(),
                "{\"tickets\": -2}",
                "Ticket quantity must be positive"
        );
    }

    @Test
    void shouldReturnClearErrorForInsufficientSeats()
            throws Exception {

        assertErrorResponse(
                bookingUrl(),
                "{\"tickets\": 101}",
                "Insufficient available seats"
        );
    }

    @Test
    void shouldReturnClearErrorForMissingTickets()
            throws Exception {

        assertErrorResponse(
                bookingUrl(),
                "{}",
                "Ticket quantity must be positive"
        );
    }
}