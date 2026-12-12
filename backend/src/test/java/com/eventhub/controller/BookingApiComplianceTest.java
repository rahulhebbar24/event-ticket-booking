package com.eventhub.controller;

import com.eventhub.exception.GlobalExceptionHandler;
import com.eventhub.model.Booking;
import com.eventhub.model.BookingStatus;
import com.eventhub.model.Event;
import com.eventhub.service.BookingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BookingApiComplianceTest {

    private MockMvc mockMvc;
    private BookingService bookingService;
    private Booking booking;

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

        Event event = mock(Event.class);

        when(event.getId()).thenReturn(1L);
        when(event.getName()).thenReturn("Music Festival");

        booking = mock(Booking.class);

        when(booking.getId()).thenReturn(100L);
        when(booking.getEvent()).thenReturn(event);
        when(booking.getQuantity()).thenReturn(2);

        when(booking.getTotalPrice())
                .thenReturn(new BigDecimal("1000.00"));

        when(booking.getBookingDateTime())
                .thenReturn(LocalDateTime.now());

        when(booking.getStatus())
                .thenReturn(BookingStatus.CONFIRMED);
    }

    // Test 1: Book tickets using the required endpoint
    @Test
    void shouldBookTicketsUsingEventEndpoint()
            throws Exception {

        when(bookingService.bookTickets(
                "rahul@example.com",
                1L,
                2
        )).thenReturn(booking);

        mockMvc.perform(
                post("/api/events/1/book")
                        .principal(() -> "rahul@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 2
                                }
                                """)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(
                        jsonPath("$.status")
                                .value("CONFIRMED")
                );

        verify(bookingService).bookTickets(
                "rahul@example.com",
                1L,
                2
        );
    }

    // Test 2: Reject booking without authentication
    @Test
    void shouldRejectUnauthenticatedBooking()
            throws Exception {

        mockMvc.perform(
                post("/api/events/1/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 2
                                }
                                """)
        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }

    // Test 3: Reject invalid ticket quantity
    @Test
    void shouldRejectInvalidTicketQuantity()
            throws Exception {

        when(bookingService.bookTickets(
                "rahul@example.com",
                1L,
                0
        )).thenThrow(
                new IllegalArgumentException(
                        "Ticket quantity must be positive"
                )
        );

        mockMvc.perform(
                post("/api/events/1/book")
                        .principal(() -> "rahul@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 0
                                }
                                """)
        ).andExpect(status().isBadRequest());
    }

    // Test 4: Retrieve personal booking history
    @Test
    void shouldRetrieveMyBookings()
            throws Exception {

        when(bookingService.getBookingHistory(
                "rahul@example.com"
        )).thenReturn(List.of(booking));

        mockMvc.perform(
                get("/api/bookings/me")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].quantity").value(2));

        verify(bookingService)
                .getBookingHistory("rahul@example.com");
    }

    // Test 5: Reject unauthenticated booking history
    @Test
    void shouldRejectUnauthenticatedBookingHistory()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings/me")
        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }

    // Test 6: Cancel booking using POST
    @Test
    void shouldCancelBookingUsingPost()
            throws Exception {

        when(booking.getStatus())
                .thenReturn(BookingStatus.CANCELLED);

        when(bookingService.cancelBooking(
                "rahul@example.com",
                100L
        )).thenReturn(booking);

        mockMvc.perform(
                post("/api/bookings/100/cancel")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(
                        jsonPath("$.status")
                                .value("CANCELLED")
                );

        verify(bookingService).cancelBooking(
                "rahul@example.com",
                100L
        );
    }

    // Test 7: Reject unauthenticated cancellation
    @Test
    void shouldRejectUnauthenticatedCancellation()
            throws Exception {

        mockMvc.perform(
                post("/api/bookings/100/cancel")
        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }
}