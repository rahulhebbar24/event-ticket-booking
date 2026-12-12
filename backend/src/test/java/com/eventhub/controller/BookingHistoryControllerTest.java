package com.eventhub.controller;

import com.eventhub.exception.BookingNotFoundException;
import com.eventhub.exception.GlobalExceptionHandler;
import com.eventhub.model.Booking;
import com.eventhub.model.Event;
import com.eventhub.model.User;
import com.eventhub.service.BookingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BookingHistoryControllerTest {

    private MockMvc mockMvc;

    private BookingService bookingService;

    private Booking booking;

    @BeforeEach
    void setUp() {

        bookingService = mock(BookingService.class);

        BookingController bookingController =
                new BookingController(bookingService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(bookingController)
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .build();

        User user = new User(
                "Rahul",
                "rahul@example.com",
                "encodedPassword"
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

        booking = new Booking(
                user,
                event,
                2
        );
    }

    // Test 1: Return booking history
    @Test
    void shouldReturnBookingHistory() throws Exception {

        when(bookingService.getBookingHistory(
                "rahul@example.com"))
                .thenReturn(List.of(booking));

        mockMvc.perform(
                get("/api/bookings")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].eventName")
                        .value("Music Concert"))
                .andExpect(jsonPath("$[0].quantity")
                        .value(2))
                .andExpect(jsonPath("$[0].totalPrice")
                        .value(1000.00))
                .andExpect(jsonPath("$[0].status")
                        .value("CONFIRMED"));

        verify(bookingService)
                .getBookingHistory("rahul@example.com");
    }

    // Test 2: Return empty booking history
    @Test
    void shouldReturnEmptyBookingHistory() throws Exception {

        when(bookingService.getBookingHistory(
                "rahul@example.com"))
                .thenReturn(List.of());

        mockMvc.perform(
                get("/api/bookings")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // Test 3: Reject unauthenticated booking history
    @Test
    void shouldRejectUnauthenticatedBookingHistory()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings")
        )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }

    // Test 4: Return individual booking details
    @Test
    void shouldReturnBookingById() throws Exception {

        when(bookingService.getBookingById(
                "rahul@example.com",
                100L
        )).thenReturn(booking);

        mockMvc.perform(
                get("/api/bookings/100")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventName")
                        .value("Music Concert"))
                .andExpect(jsonPath("$.quantity")
                        .value(2))
                .andExpect(jsonPath("$.totalPrice")
                        .value(1000.00))
                .andExpect(jsonPath("$.status")
                        .value("CONFIRMED"));

        verify(bookingService)
                .getBookingById(
                        "rahul@example.com",
                        100L
                );
    }

    // Test 5: Reject unauthenticated booking details
    @Test
    void shouldRejectUnauthenticatedBookingDetails()
            throws Exception {

        mockMvc.perform(
                get("/api/bookings/100")
        )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }

    // Test 6: Return 404 for non-existing booking
    @Test
    void shouldRejectNonExistingBooking() throws Exception {

        when(bookingService.getBookingById(
                "rahul@example.com",
                999L
        )).thenThrow(new BookingNotFoundException());

        mockMvc.perform(
                get("/api/bookings/999")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isNotFound());
    }

    // Test 7: Reject access to another user's booking
    @Test
    void shouldRejectAnotherUsersBooking() throws Exception {

        when(bookingService.getBookingById(
                "another@example.com",
                100L
        )).thenThrow(new BookingNotFoundException());

        mockMvc.perform(
                get("/api/bookings/100")
                        .principal(() -> "another@example.com")
        )
                .andExpect(status().isNotFound());
    }
}