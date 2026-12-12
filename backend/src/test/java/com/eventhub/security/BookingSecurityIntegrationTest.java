package com.eventhub.security;

import com.eventhub.model.Booking;
import com.eventhub.model.Event;
import com.eventhub.model.Role;
import com.eventhub.model.User;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.UserRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BookingSecurityIntegrationTest {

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

    private User user;
    private Event event;
    private String userToken;

    @BeforeEach
    void setUp() {

        String email = UUID.randomUUID()
                + "@example.com";

        user = userRepository.saveAndFlush(
                new User(
                        "Test User",
                        email,
                        passwordEncoder.encode("Password123")
                )
        );

        event = eventRepository.saveAndFlush(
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

        userToken = jwtService.generateToken(
                user.getEmail(),
                Role.USER
        );
    }

    private String bookingRequest(
            Long eventId,
            int quantity
    ) {

        return """
                {
                    "eventId": %d,
                    "quantity": %d
                }
                """.formatted(eventId, quantity);
    }

    // Reject booking without JWT token
    @Test
    void shouldRejectBookingWithoutToken()
            throws Exception {

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(
                                event.getId(), 2)))
                .andExpect(status().isUnauthorized());
    }

    // Reject booking with invalid JWT token
    @Test
    void shouldRejectBookingWithInvalidToken()
            throws Exception {

        mockMvc.perform(post("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(
                                event.getId(), 2)))
                .andExpect(status().isUnauthorized());
    }

    // Allow authenticated user to book tickets
    @Test
    void shouldAllowBookingWithValidToken()
            throws Exception {

        mockMvc.perform(post("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(
                                event.getId(), 2)))
                .andExpect(status().isCreated());
    }

    // Reject booking for nonexistent event
    @Test
    void shouldRejectBookingForNonexistentEvent()
            throws Exception {

        mockMvc.perform(post("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(
                                Long.MAX_VALUE, 2)))
                .andExpect(status().isNotFound());
    }

    // Reject booking when seats are insufficient
    @Test
    void shouldRejectBookingWhenSeatsAreInsufficient()
            throws Exception {

        mockMvc.perform(post("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(
                                event.getId(), 101)))
                .andExpect(status().isBadRequest());
    }

    // Verify seat deduction in database
    @Test
    void shouldReduceAvailableSeatsAfterBooking()
            throws Exception {

        Long eventId = event.getId();

        mockMvc.perform(post("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(
                                eventId, 5)))
                .andExpect(status().isCreated());

        entityManager.flush();
        entityManager.clear();

        Event updatedEvent = eventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(
                95,
                updatedEvent.getSeatsAvailable()
        );
    }

    // Verify booking belongs to authenticated user
    @Test
    void shouldAssociateBookingWithAuthenticatedUser()
            throws Exception {

        Long userId = user.getId();
        Long eventId = event.getId();

        mockMvc.perform(post("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(
                                eventId, 3)))
                .andExpect(status().isCreated());

        entityManager.flush();
        entityManager.clear();

        List<Booking> bookings =
                bookingRepository.findByUserId(userId);

        assertEquals(1, bookings.size());

        Booking booking = bookings.get(0);

        assertEquals(
                userId,
                booking.getUser().getId()
        );

        assertEquals(
                eventId,
                booking.getEvent().getId()
        );

        assertEquals(3, booking.getQuantity());

        assertEquals(
                0,
                new BigDecimal("1500.00")
                        .compareTo(booking.getTotalPrice())
        );
    }
}