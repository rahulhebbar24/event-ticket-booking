package com.eventhub.service;

import com.eventhub.model.Booking;
import com.eventhub.model.BookingStatus;
import com.eventhub.model.Event;
import com.eventhub.model.User;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class BookingServiceTest {

    private BookingRepository bookingRepository;
    private EventRepository eventRepository;
    private UserRepository userRepository;
    private BookingService bookingService;

    private User user;
    private Event event;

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
                "Test User",
                "test@example.com",
                "encoded-password"
        );

        event = new Event(
                "EVT001",
                "Music Concert",
                "Bengaluru",
                "Music",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("500.00"),
                100
        );

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(user));

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(event));

        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }

    @Test
    void shouldBookTicketsSuccessfully() {

        Booking booking = bookingService.bookTickets(
                "test@example.com", 1L, 2
        );

        assertNotNull(booking);
        assertEquals(2, booking.getQuantity());
        assertEquals(BookingStatus.CONFIRMED,
                booking.getStatus());
    }

    @Test
    void shouldCalculateTotalPriceCorrectly() {

        Booking booking = bookingService.bookTickets(
                "test@example.com", 1L, 3
        );

        assertEquals(
                new BigDecimal("1500.00"),
                booking.getTotalPrice()
        );
    }

    @Test
    void shouldReduceAvailableSeats() {

        bookingService.bookTickets(
                "test@example.com", 1L, 5
        );

        assertEquals(95, event.getSeatsAvailable());
    }

    @Test
    void shouldSaveBookingInRepository() {

        bookingService.bookTickets(
                "test@example.com", 1L, 2
        );

        verify(bookingRepository)
                .save(any(Booking.class));
    }

    @Test
    void shouldRejectZeroQuantity() {

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.bookTickets(
                        "test@example.com", 1L, 0
                )
        );
    }

    @Test
    void shouldRejectNegativeQuantity() {

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.bookTickets(
                        "test@example.com", 1L, -2
                )
        );
    }

    @Test
    void shouldRejectNullQuantity() {

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.bookTickets(
                        "test@example.com", 1L, null
                )
        );
    }

    @Test
    void shouldRejectBookingWhenSeatsAreInsufficient() {

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.bookTickets(
                        "test@example.com", 1L, 101
                )
        );

        assertEquals(100, event.getSeatsAvailable());

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }

    @Test
    void shouldAllowBookingAllAvailableSeats() {

        Booking booking = bookingService.bookTickets(
                "test@example.com", 1L, 100
        );

        assertNotNull(booking);
        assertEquals(0, event.getSeatsAvailable());
    }

    @Test
    void shouldRejectBookingForPastEvent() {

        Event pastEvent = new Event(
                "EVT002",
                "Past Concert",
                "Bengaluru",
                "Music",
                LocalDateTime.now().minusDays(1),
                new BigDecimal("500.00"),
                100
        );

        when(eventRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(pastEvent));

        assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.bookTickets(
                        "test@example.com", 2L, 2
                )
        );

        verify(bookingRepository, never())
                .save(any(Booking.class));
    }
}