package com.eventhub.security;

import com.eventhub.model.Booking;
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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EventDeletionSafetyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    private User user;
    private Event event;
    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() {

        user = userRepository.saveAndFlush(
                new User(
                        "Test User",
                        UUID.randomUUID() + "@example.com",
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

        adminToken = jwtService.generateToken(
                "admin@example.com",
                Role.ADMIN
        );

        userToken = jwtService.generateToken(
                user.getEmail(),
                Role.USER
        );
    }

    @Test
    void shouldDeleteEventWithoutBookings() throws Exception {

        Long eventId = event.getId();

        mockMvc.perform(
                delete("/api/events/" + eventId)
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
        ).andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();

        assertFalse(eventRepository.existsById(eventId));
    }

    @Test
    void shouldRejectDeletionWhenConfirmedBookingsExist()
            throws Exception {

        Booking booking = createBooking();

        assertDeletionRejected(booking.getId());
    }

    @Test
    void shouldRejectDeletionWhenCancelledBookingsExist()
            throws Exception {

        Booking booking = createBooking();

        booking.cancel();
        event.restoreSeats(2);

        bookingRepository.saveAndFlush(booking);
        eventRepository.saveAndFlush(event);

        assertDeletionRejected(booking.getId());
    }

    @Test
    void shouldRejectDeletionOfNonExistingEvent()
            throws Exception {

        mockMvc.perform(
                delete("/api/events/" + Long.MAX_VALUE)
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
        ).andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectDeletionByRegularUser()
            throws Exception {

        mockMvc.perform(
                delete("/api/events/" + event.getId())
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isForbidden());

        assertTrue(
                eventRepository.existsById(event.getId())
        );
    }

    @Test
    void shouldRejectDeletionWithoutAuthentication()
            throws Exception {

        mockMvc.perform(
                delete("/api/events/" + event.getId())
        ).andExpect(status().isUnauthorized());

        assertTrue(
                eventRepository.existsById(event.getId())
        );
    }

    private Booking createBooking() {

        event.reduceSeats(2);

        eventRepository.saveAndFlush(event);

        return bookingRepository.saveAndFlush(
                new Booking(user, event, 2)
        );
    }

    private void assertDeletionRejected(Long bookingId)
            throws Exception {

        Long eventId = event.getId();
        Integer availableSeats = event.getSeatsAvailable();

        mockMvc.perform(
                delete("/api/events/" + eventId)
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        )
        )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Cannot delete an event with existing bookings"
                ));

        entityManager.flush();
        entityManager.clear();

        assertTrue(eventRepository.existsById(eventId));

        assertTrue(
                bookingRepository.existsById(bookingId)
        );

        Event preservedEvent = eventRepository
                .findById(eventId)
                .orElseThrow();

        assertEquals(
                availableSeats,
                preservedEvent.getSeatsAvailable()
        );
    }
}