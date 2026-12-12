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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BookingHistorySecurityIntegrationTest {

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
    private String emptyUserToken;

    private Long bookingId;
    private Long anotherBookingId;

    @BeforeEach
    void setUp() {

        User user = createUser("First User");
        User anotherUser = createUser("Second User");
        User emptyUser = createUser("Third User");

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

        Booking booking = bookingRepository.saveAndFlush(
                new Booking(user, event, 2)
        );

        Booking anotherBooking =
                bookingRepository.saveAndFlush(
                        new Booking(anotherUser, event, 3)
                );

        bookingId = booking.getId();
        anotherBookingId = anotherBooking.getId();

        userToken = jwtService.generateToken(
                user.getEmail(),
                Role.USER
        );

        anotherUserToken = jwtService.generateToken(
                anotherUser.getEmail(),
                Role.USER
        );

        emptyUserToken = jwtService.generateToken(
                emptyUser.getEmail(),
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

    // Reject booking history without authentication
    @Test
    void shouldRejectHistoryWithoutToken()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings")
        ).andExpect(status().isUnauthorized());
    }

    // Reject booking details without authentication
    @Test
    void shouldRejectBookingDetailsWithoutToken()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings/" + bookingId)
        ).andExpect(status().isUnauthorized());
    }

    // Reject invalid JWT token
    @Test
    void shouldRejectHistoryWithInvalidToken()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
        ).andExpect(status().isUnauthorized());
    }

    // Return only authenticated user's bookings
    @Test
    void shouldReturnOnlyOwnBookingHistory()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(bookingId))
                .andExpect(jsonPath("$[0].quantity")
                        .value(2))
                .andExpect(jsonPath("$[0].eventName")
                        .value("Music Festival"));
    }

    // Return empty history for user without bookings
    @Test
    void shouldReturnEmptyBookingHistory()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + emptyUserToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // Allow user to retrieve their own booking
    @Test
    void shouldReturnOwnBookingDetails()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings/" + bookingId)
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(bookingId))
                .andExpect(jsonPath("$.quantity")
                        .value(2))
                .andExpect(jsonPath("$.totalPrice")
                        .value(1000.00))
                .andExpect(jsonPath("$.status")
                        .value("CONFIRMED"));
    }

    // Prevent access to another user's booking
    @Test
    void shouldRejectAnotherUsersBooking()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings/" + anotherBookingId)
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isNotFound());
    }

    // Return 404 for nonexistent booking
    @Test
    void shouldReturnNotFoundForMissingBooking()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings/" + Long.MAX_VALUE)
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isNotFound());
    }

    // Verify second user sees only their own booking
    @Test
    void shouldIsolateBookingHistoryBetweenUsers()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings")
                        .header(
                                "Authorization",
                                "Bearer " + anotherUserToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(anotherBookingId))
                .andExpect(jsonPath("$[0].quantity")
                        .value(3));
    }
}