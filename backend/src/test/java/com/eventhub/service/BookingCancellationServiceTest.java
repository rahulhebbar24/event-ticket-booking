package com.eventhub.service;

import com.eventhub.exception.BookingNotFoundException;
import com.eventhub.model.Booking;
import com.eventhub.model.BookingStatus;
import com.eventhub.model.Event;
import com.eventhub.model.User;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingCancellationServiceTest {

    private BookingRepository bookingRepository;
    private EventRepository eventRepository;
    private UserRepository userRepository;

    private BookingService bookingService;

    private User user;
    private Event event;
    private Booking booking;

    @BeforeEach
    void setUp() {

        bookingRepository = mock(BookingRepository.class);
        eventRepository = mock(EventRepository.class);
        userRepository = mock(UserRepository.class);

        bookingService = new BookingService(
                bookingRepository,
                eventRepository,
                userRepository
        );

        user = new User(
                "Rahul",
                "rahul@example.com",
                "encodedPassword"
        );

        ReflectionTestUtils.setField(user, "id", 1L);

        event = new Event(
                "EVT001",
                "Music Concert",
                "Bengaluru",
                "Music",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("500.00"),
                100
        );

        ReflectionTestUtils.setField(event, "id", 10L);

        event.reduceSeats(5);

        booking = new Booking(user, event, 5);

        ReflectionTestUtils.setField(booking, "id", 100L);

        when(userRepository.findByEmail("rahul@example.com"))
                .thenReturn(Optional.of(user));

        when(bookingRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(booking));

        when(eventRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(event));

        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }

    // Test 1: Successful cancellation
    @Test
    void shouldCancelBookingSuccessfully() {

        Booking cancelledBooking =
                bookingService.cancelBooking(
                        "rahul@example.com",
                        100L
                );

        assertNotNull(cancelledBooking);

        verify(bookingRepository).save(booking);
    }

    // Test 2: Update booking status
    @Test
    void shouldChangeBookingStatusToCancelled() {

        Booking cancelledBooking =
                bookingService.cancelBooking(
                        "rahul@example.com",
                        100L
                );

        assertEquals(
                BookingStatus.CANCELLED,
                cancelledBooking.getStatus()
        );
    }

    // Test 3: Restore available seats
    @Test
    void shouldRestoreAvailableSeats() {

        assertEquals(95, event.getSeatsAvailable());

        bookingService.cancelBooking(
                "rahul@example.com",
                100L
        );

        assertEquals(100, event.getSeatsAvailable());
    }

    // Test 4: Prevent duplicate cancellation
    @Test
    void shouldRejectAlreadyCancelledBooking() {

        bookingService.cancelBooking(
                "rahul@example.com",
                100L
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.cancelBooking(
                        "rahul@example.com",
                        100L
                )
        );

        assertEquals(100, event.getSeatsAvailable());

        verify(bookingRepository, times(1))
                .save(booking);
    }

    // Test 5: Prevent cancellation by another user
    @Test
    void shouldRejectAnotherUsersBooking() {

        User anotherUser = new User(
                "Another User",
                "another@example.com",
                "encodedPassword"
        );

        ReflectionTestUtils.setField(
                anotherUser,
                "id",
                2L
        );

        when(userRepository.findByEmail(
                "another@example.com"))
                .thenReturn(Optional.of(anotherUser));

        assertThrows(
                BookingNotFoundException.class,
                () -> bookingService.cancelBooking(
                        "another@example.com",
                        100L
                )
        );

        assertEquals(95, event.getSeatsAvailable());

        assertEquals(
                BookingStatus.CONFIRMED,
                booking.getStatus()
        );

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    // Test 6: Reject nonexistent booking
    @Test
    void shouldRejectNonExistingBooking() {

        when(bookingRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                BookingNotFoundException.class,
                () -> bookingService.cancelBooking(
                        "rahul@example.com",
                        999L
                )
        );
    }

    // Test 7: Reject invalid booking ID
    @Test
    void shouldRejectInvalidBookingId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.cancelBooking(
                        "rahul@example.com",
                        -1L
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.cancelBooking(
                        "rahul@example.com",
                        null
                )
        );
    }

    // Test 8: Reject invalid user email
    @Test
    void shouldRejectInvalidUserEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.cancelBooking(
                        "",
                        100L
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.cancelBooking(
                        null,
                        100L
                )
        );
    }

    // Test 9: Prevent cancellation after event starts
    @Test
    void shouldRejectCancellationAfterEventStarts() {

        ReflectionTestUtils.setField(
                event,
                "eventDateTime",
                LocalDateTime.now().minusHours(1)
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.cancelBooking(
                        "rahul@example.com",
                        100L
                )
        );

        assertEquals(
                "Cannot cancel booking after event starts",
                exception.getMessage()
        );

        assertEquals(95, event.getSeatsAvailable());

        assertEquals(
                BookingStatus.CONFIRMED,
                booking.getStatus()
        );

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    // Test 10: Prevent cancellation when start time is reached
    @Test
    void shouldRejectCancellationAtEventStartTime() {

        ReflectionTestUtils.setField(
                event,
                "eventDateTime",
                LocalDateTime.now()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.cancelBooking(
                        "rahul@example.com",
                        100L
                )
        );

        assertEquals(95, event.getSeatsAvailable());

        assertEquals(
                BookingStatus.CONFIRMED,
                booking.getStatus()
        );

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }
}