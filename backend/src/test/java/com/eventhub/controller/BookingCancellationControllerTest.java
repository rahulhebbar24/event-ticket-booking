package com.eventhub.controller;

import com.eventhub.exception.BookingNotFoundException;
import com.eventhub.exception.GlobalExceptionHandler;
import com.eventhub.model.Booking;
import com.eventhub.model.Event;
import com.eventhub.model.User;
import com.eventhub.service.BookingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BookingCancellationControllerTest {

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

        ReflectionTestUtils.setField(user, "id", 1L);

        Event event = new Event(
                "EVT001",
                "Music Concert",
                "Bengaluru",
                "Music",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("500.00"),
                100
        );

        ReflectionTestUtils.setField(event, "id", 10L);

        booking = new Booking(user, event, 5);

        ReflectionTestUtils.setField(
                booking,
                "id",
                100L
        );

        booking.cancel();
    }

    @Test
    void shouldCancelBookingSuccessfully() throws Exception {

        when(bookingService.cancelBooking(
                "rahul@example.com", 100L))
                .thenReturn(booking);

        mockMvc.perform(
                patch("/api/bookings/100/cancel")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        verify(bookingService).cancelBooking(
                "rahul@example.com",
                100L
        );
    }

    @Test
    void shouldReturnCancelledBookingDetails() throws Exception {

        when(bookingService.cancelBooking(
                "rahul@example.com", 100L))
                .thenReturn(booking);

        mockMvc.perform(
                patch("/api/bookings/100/cancel")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventId").value(10))
                .andExpect(jsonPath("$.eventName")
                        .value("Music Concert"))
                .andExpect(jsonPath("$.quantity").value(5))
                .andExpect(jsonPath("$.totalPrice").value(2500))
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));
    }

    @Test
    void shouldRejectUnauthenticatedUser() throws Exception {

        mockMvc.perform(
                patch("/api/bookings/100/cancel")
        )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldRejectAnotherUsersBooking() throws Exception {

        when(bookingService.cancelBooking(
                "another@example.com", 100L))
                .thenThrow(new BookingNotFoundException());

        mockMvc.perform(
                patch("/api/bookings/100/cancel")
                        .principal(() -> "another@example.com")
        )
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectNonExistingBooking() throws Exception {

        when(bookingService.cancelBooking(
                "rahul@example.com", 999L))
                .thenThrow(new BookingNotFoundException());

        mockMvc.perform(
                patch("/api/bookings/999/cancel")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectAlreadyCancelledBooking() throws Exception {

        when(bookingService.cancelBooking(
                "rahul@example.com", 100L))
                .thenThrow(new IllegalArgumentException(
                        "Booking is already cancelled"
                ));

        mockMvc.perform(
                patch("/api/bookings/100/cancel")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectInvalidBookingId() throws Exception {

        when(bookingService.cancelBooking(
                "rahul@example.com", -1L))
                .thenThrow(new IllegalArgumentException(
                        "Invalid booking ID"
                ));

        mockMvc.perform(
                patch("/api/bookings/-1/cancel")
                        .principal(() -> "rahul@example.com")
        )
                .andExpect(status().isBadRequest());
    }
}