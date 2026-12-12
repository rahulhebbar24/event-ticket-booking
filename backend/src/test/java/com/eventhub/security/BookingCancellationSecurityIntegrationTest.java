package com.eventhub.security;

import com.eventhub.model.Booking;
import com.eventhub.model.BookingStatus;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BookingCancellationSecurityIntegrationTest {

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

    private String userToken;
    private String anotherUserToken;

    private Long bookingId;
    private Long eventId;

    @BeforeEach
    void setUp() {

        User user = createUser("First User");
        User anotherUser = createUser("Second User");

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

        event.reduceSeats(5);

        eventRepository.saveAndFlush(event);

        Booking booking = bookingRepository.saveAndFlush(
                new Booking(user, event, 5)
        );

        bookingId = booking.getId();
        eventId = event.getId();

        userToken = jwtService.generateToken(
                user.getEmail(),
                Role.USER
        );

        anotherUserToken = jwtService.generateToken(
                anotherUser.getEmail(),
                Role.USER
        );

        entityManager.flush();
        entityManager.clear();
    }

    private User createUser(String name) {

        return userRepository.saveAndFlush(
                new User(
                        name,
                        UUID.randomUUID() + "@example.com",
                        passwordEncoder.encode("Password123")
                )
        );
    }

    @Test
    void shouldCancelOwnBooking() throws Exception {

        mockMvc.perform(
                patch("/api/bookings/" + bookingId + "/cancel")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bookingId))
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        entityManager.flush();
        entityManager.clear();

        Booking updatedBooking = bookingRepository
                .findById(bookingId)
                .orElseThrow();

        assertEquals(
                BookingStatus.CANCELLED,
                updatedBooking.getStatus()
        );
    }

    @Test
    void shouldRestoreSeatsAfterCancellation()
            throws Exception {

        assertEquals(
                95,
                eventRepository.findById(eventId)
                        .orElseThrow()
                        .getSeatsAvailable()
        );

        mockMvc.perform(
                patch("/api/bookings/" + bookingId + "/cancel")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        assertEquals(
                100,
                eventRepository.findById(eventId)
                        .orElseThrow()
                        .getSeatsAvailable()
        );
    }

    @Test
    void shouldRejectCancellationWithoutToken()
            throws Exception {

        mockMvc.perform(
                patch("/api/bookings/" + bookingId + "/cancel")
        ).andExpect(status().isUnauthorized());

        assertBookingUnchanged();
    }

    @Test
    void shouldRejectCancellationWithInvalidToken()
            throws Exception {

        mockMvc.perform(
                patch("/api/bookings/" + bookingId + "/cancel")
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
        ).andExpect(status().isUnauthorized());

        assertBookingUnchanged();
    }

    @Test
    void shouldRejectAnotherUsersCancellation()
            throws Exception {

        mockMvc.perform(
                patch("/api/bookings/" + bookingId + "/cancel")
                        .header(
                                "Authorization",
                                "Bearer " + anotherUserToken
                        )
        ).andExpect(status().isNotFound());

        assertBookingUnchanged();
    }

    @Test
    void shouldRejectNonExistingBooking()
            throws Exception {

        mockMvc.perform(
                patch("/api/bookings/" + Long.MAX_VALUE + "/cancel")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isNotFound());
    }

    @Test
    void shouldPreventDuplicateCancellation()
            throws Exception {

        mockMvc.perform(
                patch("/api/bookings/" + bookingId + "/cancel")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(
                patch("/api/bookings/" + bookingId + "/cancel")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isBadRequest());

        entityManager.clear();

        assertEquals(
                100,
                eventRepository.findById(eventId)
                        .orElseThrow()
                        .getSeatsAvailable()
        );
    }

    @Test
    void shouldShowCancelledBookingInHistory()
            throws Exception {

        mockMvc.perform(
                patch("/api/bookings/" + bookingId + "/cancel")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(
                get("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(bookingId))
                .andExpect(jsonPath("$[0].status")
                        .value("CANCELLED"));
    }

    private void assertBookingUnchanged() {

        entityManager.flush();
        entityManager.clear();

        assertEquals(
                BookingStatus.CONFIRMED,
                bookingRepository.findById(bookingId)
                        .orElseThrow()
                        .getStatus()
        );

        assertEquals(
                95,
                eventRepository.findById(eventId)
                        .orElseThrow()
                        .getSeatsAvailable()
        );
    }
}