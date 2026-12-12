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
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BookingApiSecurityIntegrationTest {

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
    private Long anotherUserId;
    private Long eventId;

    private String userToken;
    private String anotherUserToken;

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

        userId = user.getId();
        anotherUserId = anotherUser.getId();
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

    private String bookingUrl() {
        return "/api/events/" + eventId + "/book";
    }

    private String bookingRequest(int tickets) {

        return """
                {
                    "tickets": %d
                }
                """.formatted(tickets);
    }

    private String cancellationUrl(Long bookingId) {
        return "/api/bookings/" + bookingId + "/cancel";
    }

    private Booking createBooking(Long ownerId, int quantity) {

        User owner = userRepository.findById(ownerId)
                .orElseThrow();

        Event event = eventRepository.findById(eventId)
                .orElseThrow();

        event.reduceSeats(quantity);

        eventRepository.saveAndFlush(event);

        Booking booking = bookingRepository.saveAndFlush(
                new Booking(owner, event, quantity)
        );

        entityManager.flush();
        entityManager.clear();

        return booking;
    }

    private void assertAvailableSeats(int expected) {

        entityManager.flush();
        entityManager.clear();

        Event event = eventRepository.findById(eventId)
                .orElseThrow();

        assertEquals(expected, event.getSeatsAvailable());
    }

    private void assertBookingStatus(
            Long bookingId,
            BookingStatus expected
    ) {

        entityManager.flush();
        entityManager.clear();

        Booking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow();

        assertEquals(expected, booking.getStatus());
    }

    // TEST 1: Book tickets using the new endpoint

    @Test
    void shouldBookTicketsUsingNewEndpoint()
            throws Exception {

        mockMvc.perform(
                post(bookingUrl())
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(2))
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventId").value(eventId))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.totalPrice").value(1000.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        assertAvailableSeats(98);

        List<Booking> bookings =
                bookingRepository.findByUserId(userId);

        assertEquals(1, bookings.size());

        Booking booking = bookings.get(0);

        assertEquals(userId, booking.getUser().getId());
        assertEquals(eventId, booking.getEvent().getId());
        assertEquals(2, booking.getQuantity());
    }

    // TEST 2: Reject booking without JWT

    @Test
    void shouldRejectNewBookingWithoutToken()
            throws Exception {

        mockMvc.perform(
                post(bookingUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(2))
        ).andExpect(status().isUnauthorized());

        assertAvailableSeats(100);

        assertTrue(
                bookingRepository.findByUserId(userId).isEmpty()
        );
    }

    // TEST 3: Reject invalid JWT

    @Test
    void shouldRejectNewBookingWithInvalidToken()
            throws Exception {

        mockMvc.perform(
                post(bookingUrl())
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(2))
        ).andExpect(status().isUnauthorized());

        assertAvailableSeats(100);
    }

    // TEST 4: Reject invalid ticket quantity

    @Test
    void shouldRejectInvalidTicketQuantity()
            throws Exception {

        mockMvc.perform(
                post(bookingUrl())
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(0))
        ).andExpect(status().isBadRequest());

        assertAvailableSeats(100);

        assertTrue(
                bookingRepository.findByUserId(userId).isEmpty()
        );
    }

    // TEST 5: Reject booking when seats are insufficient

    @Test
    void shouldRejectBookingBeyondAvailableSeats()
            throws Exception {

        mockMvc.perform(
                post(bookingUrl())
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingRequest(101))
        ).andExpect(status().isBadRequest());

        assertAvailableSeats(100);

        assertTrue(
                bookingRepository.findByUserId(userId).isEmpty()
        );
    }

    // TEST 6: Return only authenticated user's bookings

    @Test
    void shouldReturnOnlyOwnBookingsFromMeEndpoint()
            throws Exception {

        Booking ownBooking = createBooking(userId, 2);

        createBooking(anotherUserId, 3);

        mockMvc.perform(
                get("/api/bookings/me")
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(ownBooking.getId()))
                .andExpect(jsonPath("$[0].quantity").value(2));
    }

    // TEST 7: Reject unauthenticated booking history

    @Test
    void shouldRejectMeEndpointWithoutToken()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings/me")
        ).andExpect(status().isUnauthorized());
    }

    // TEST 8: Reject booking history with invalid JWT

    @Test
    void shouldRejectMeEndpointWithInvalidToken()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings/me")
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
        ).andExpect(status().isUnauthorized());
    }

    // TEST 9: Cancel booking using POST endpoint

    @Test
    void shouldCancelOwnBookingUsingPostEndpoint()
            throws Exception {

        Booking booking = createBooking(userId, 5);

        assertAvailableSeats(95);

        mockMvc.perform(
                post(cancellationUrl(booking.getId()))
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(booking.getId()))
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        assertBookingStatus(
                booking.getId(),
                BookingStatus.CANCELLED
        );

        assertAvailableSeats(100);
    }

    // TEST 10: Prevent cancellation of another user's booking

    @Test
    void shouldRejectAnotherUsersBookingCancellation()
            throws Exception {

        Booking booking = createBooking(userId, 5);

        mockMvc.perform(
                post(cancellationUrl(booking.getId()))
                        .header(
                                "Authorization",
                                "Bearer " + anotherUserToken
                        )
        ).andExpect(status().isNotFound());

        assertBookingStatus(
                booking.getId(),
                BookingStatus.CONFIRMED
        );

        assertAvailableSeats(95);
    }

    // TEST 11: Reject cancellation without authentication

    @Test
    void shouldRejectPostCancellationWithoutToken()
            throws Exception {

        Booking booking = createBooking(userId, 5);

        mockMvc.perform(
                post(cancellationUrl(booking.getId()))
        ).andExpect(status().isUnauthorized());

        assertBookingStatus(
                booking.getId(),
                BookingStatus.CONFIRMED
        );

        assertAvailableSeats(95);
    }

    // TEST 12: Prevent duplicate cancellation

    @Test
    void shouldPreventDuplicatePostCancellation()
            throws Exception {

        Booking booking = createBooking(userId, 5);

        mockMvc.perform(
                post(cancellationUrl(booking.getId()))
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isOk());

        assertAvailableSeats(100);

        mockMvc.perform(
                post(cancellationUrl(booking.getId()))
                        .header(
                                "Authorization",
                                "Bearer " + userToken
                        )
        ).andExpect(status().isBadRequest());

        assertBookingStatus(
                booking.getId(),
                BookingStatus.CANCELLED
        );

        assertAvailableSeats(100);
    }
}