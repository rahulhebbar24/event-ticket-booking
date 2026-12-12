package com.eventhub.service;

import com.eventhub.model.Booking;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingHistoryServiceTest {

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
                "encoded-password"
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

        booking = new Booking(user, event, 2);

        ReflectionTestUtils.setField(booking, "id", 100L);
    }

    @Test
    void shouldReturnUserBookingHistory() {

        when(userRepository.findByEmail("rahul@example.com"))
                .thenReturn(Optional.of(user));

        when(bookingRepository.findByUserId(1L))
                .thenReturn(List.of(booking));

        List<Booking> bookings =
                bookingService.getBookingHistory(
                        "rahul@example.com"
                );

        assertNotNull(bookings);
        assertEquals(1, bookings.size());
        assertEquals(100L, bookings.get(0).getId());
    }

    @Test
    void shouldReturnEmptyHistoryWhenNoBookingsExist() {

        when(userRepository.findByEmail("rahul@example.com"))
                .thenReturn(Optional.of(user));

        when(bookingRepository.findByUserId(1L))
                .thenReturn(List.of());

        List<Booking> bookings =
                bookingService.getBookingHistory(
                        "rahul@example.com"
                );

        assertNotNull(bookings);
        assertTrue(bookings.isEmpty());
    }

    @Test
    void shouldRejectHistoryForUnknownUser() {

        when(userRepository.findByEmail("unknown@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.getBookingHistory(
                        "unknown@example.com"
                )
        );
    }

    @Test
    void shouldReturnBookingDetailsForOwner() {

        when(userRepository.findByEmail("rahul@example.com"))
                .thenReturn(Optional.of(user));

        when(bookingRepository.findById(100L))
                .thenReturn(Optional.of(booking));

        Booking result = bookingService.getBookingById(
                "rahul@example.com",
                100L
        );

        assertNotNull(result);
        assertEquals(100L, result.getId());
        assertEquals(2, result.getQuantity());
    }

    @Test
    void shouldRejectNonExistingBooking() {

        when(userRepository.findByEmail("rahul@example.com"))
                .thenReturn(Optional.of(user));

        when(bookingRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.getBookingById(
                        "rahul@example.com",
                        999L
                )
        );
    }

    @Test
    void shouldRejectAccessToAnotherUsersBooking() {

        User anotherUser = new User(
                "Another User",
                "another@example.com",
                "encoded-password"
        );

        ReflectionTestUtils.setField(
                anotherUser, "id", 2L
        );

        when(userRepository.findByEmail("another@example.com"))
                .thenReturn(Optional.of(anotherUser));

        when(bookingRepository.findById(100L))
                .thenReturn(Optional.of(booking));

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.getBookingById(
                        "another@example.com",
                        100L
                )
        );
    }

    @Test
    void shouldRejectBlankEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.getBookingHistory("")
        );
    }

    @Test
    void shouldRejectInvalidBookingId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.getBookingById(
                        "rahul@example.com",
                        -1L
                )
        );
    }
}