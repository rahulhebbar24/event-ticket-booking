package com.eventhub.controller;

import com.eventhub.exception.EventNotFoundException;
import com.eventhub.exception.GlobalExceptionHandler;
import com.eventhub.model.Booking;
import com.eventhub.model.Event;
import com.eventhub.model.User;
import com.eventhub.service.BookingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BookingControllerTest {

    private MockMvc mockMvc;
    private BookingService bookingService;

    @BeforeEach
    void setUp() {

        bookingService = mock(BookingService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new BookingController(bookingService)
                )
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .build();
    }

    @Test
    void shouldBookTicketsSuccessfully() throws Exception {

        User user = new User(
                "Test User",
                "test@example.com",
                "encoded-password"
        );

        Event event = new Event(
                "EVT001",
                "Music Concert",
                "Bengaluru",
                "Music",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("500.00"),
                100
        );

        Booking booking = new Booking(user, event, 2);

        when(bookingService.bookTickets(
                "test@example.com", 1L, 2
        )).thenReturn(booking);

        mockMvc.perform(
                post("/api/bookings")
                        .principal(() -> "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventId": 1,
                                    "quantity": 2
                                }
                                """)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventName")
                        .value("Music Concert"))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.totalPrice").value(1000))
                .andExpect(jsonPath("$.status")
                        .value("CONFIRMED"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(bookingService).bookTickets(
                "test@example.com", 1L, 2
        );
    }

    @Test
    void shouldRejectInvalidQuantity() throws Exception {

        when(bookingService.bookTickets(
                "test@example.com", 1L, 0
        )).thenThrow(new IllegalArgumentException(
                "Ticket quantity must be positive"
        ));

        mockMvc.perform(
                post("/api/bookings")
                        .principal(() -> "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventId": 1,
                                    "quantity": 0
                                }
                                """)
        ).andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectInsufficientSeats() throws Exception {

        when(bookingService.bookTickets(
                "test@example.com", 1L, 101
        )).thenThrow(new IllegalArgumentException(
                "Insufficient available seats"
        ));

        mockMvc.perform(
                post("/api/bookings")
                        .principal(() -> "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventId": 1,
                                    "quantity": 101
                                }
                                """)
        ).andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnNotFoundWhenEventDoesNotExist()
            throws Exception {

        when(bookingService.bookTickets(
                "test@example.com", 999L, 2
        )).thenThrow(new EventNotFoundException(999L));

        mockMvc.perform(
                post("/api/bookings")
                        .principal(() -> "test@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventId": 999,
                                    "quantity": 2
                                }
                                """)
        ).andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectUnauthenticatedBooking()
            throws Exception {

        mockMvc.perform(
                post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "eventId": 1,
                                    "quantity": 2
                                }
                                """)
        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }
}