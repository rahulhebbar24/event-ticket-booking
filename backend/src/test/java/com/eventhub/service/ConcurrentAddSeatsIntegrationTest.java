package com.eventhub.service;

import com.eventhub.model.Booking;
import com.eventhub.model.BookingStatus;
import com.eventhub.model.Event;
import com.eventhub.model.User;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ConcurrentAddSeatsIntegrationTest {

    @Autowired
    private EventService eventService;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User user;
    private Event event;

    @BeforeEach
    void setUp() {

        user = userRepository.saveAndFlush(
                new User(
                        "Concurrent Test User",
                        UUID.randomUUID() + "@example.com",
                        passwordEncoder.encode("Password123")
                )
        );

        event = eventRepository.saveAndFlush(
                new Event(
                        "EVT-" + UUID.randomUUID(),
                        "Concurrent Add Seats Event",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().plusDays(10),
                        new BigDecimal("500.00"),
                        100
                )
        );
    }

    @AfterEach
    void cleanUp() {

        if (event != null) {

            bookingRepository.deleteAll(
                    bookingRepository.findByEventId(
                            event.getId()
                    )
            );

            eventRepository.deleteById(event.getId());
        }

        if (user != null) {
            userRepository.deleteById(user.getId());
        }
    }

    // Test 1: Two simultaneous seat additions
    @Test
    void shouldPreventLostUpdatesDuringConcurrentSeatAddition()
            throws Exception {

        assertAvailableSeats(100);

        runConcurrently(
                () -> eventService.addSeats(
                        event.getId(),
                        50
                ),

                () -> eventService.addSeats(
                        event.getId(),
                        30
                )
        );

        // 100 + 50 + 30 = 180
        assertAvailableSeats(180);
    }

    // Test 2: Add seats while a user books tickets
    @Test
    void shouldHandleConcurrentSeatAdditionAndBooking()
            throws Exception {

        assertAvailableSeats(100);

        runConcurrently(
                () -> eventService.addSeats(
                        event.getId(),
                        50
                ),

                () -> bookingService.bookTickets(
                        user.getEmail(),
                        event.getId(),
                        20
                )
        );

        // 100 + 50 - 20 = 130
        assertAvailableSeats(130);

        List<Booking> bookings =
                bookingRepository.findByEventId(
                        event.getId()
                );

        assertEquals(1, bookings.size());

        assertEquals(
                20,
                bookings.get(0).getQuantity()
        );

        assertEquals(
                BookingStatus.CONFIRMED,
                bookings.get(0).getStatus()
        );
    }

    // Test 3: Add seats while a user cancels tickets
    @Test
    void shouldHandleConcurrentSeatAdditionAndCancellation()
            throws Exception {

        Booking booking = bookingService.bookTickets(
                user.getEmail(),
                event.getId(),
                20
        );

        Long bookingId = booking.getId();

        // 100 - 20 = 80
        assertAvailableSeats(80);

        runConcurrently(
                () -> eventService.addSeats(
                        event.getId(),
                        50
                ),

                () -> bookingService.cancelBooking(
                        user.getEmail(),
                        bookingId
                )
        );

        // 80 + 50 + 20 = 150
        assertAvailableSeats(150);

        Booking updatedBooking = bookingRepository
                .findById(bookingId)
                .orElseThrow();

        assertEquals(
                BookingStatus.CANCELLED,
                updatedBooking.getStatus()
        );

        assertEquals(
                1,
                bookingRepository.findByEventId(
                        event.getId()
                ).size()
        );
    }

    // Helper: Verify current database seat availability
    private void assertAvailableSeats(int expectedSeats) {

        Event updatedEvent = eventRepository
                .findById(event.getId())
                .orElseThrow();

        assertEquals(
                expectedSeats,
                updatedEvent.getSeatsAvailable()
        );
    }

    // Helper: Execute two operations concurrently
    private void runConcurrently(
            Runnable firstOperation,
            Runnable secondOperation
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch readyLatch =
                new CountDownLatch(2);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        try {

            Future<Void> firstResult =
                    executor.submit(() -> {

                        readyLatch.countDown();

                        startLatch.await();

                        firstOperation.run();

                        return null;
                    });

            Future<Void> secondResult =
                    executor.submit(() -> {

                        readyLatch.countDown();

                        startLatch.await();

                        secondOperation.run();

                        return null;
                    });

            assertTrue(
                    readyLatch.await(
                            10,
                            TimeUnit.SECONDS
                    ),
                    "Both operations must be ready"
            );

            // Release both operations together
            startLatch.countDown();

            firstResult.get(
                    20,
                    TimeUnit.SECONDS
            );

            secondResult.get(
                    20,
                    TimeUnit.SECONDS
            );

        } finally {

            startLatch.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            20,
                            TimeUnit.SECONDS
                    ),
                    "Executor must terminate"
            );
        }
    }
    @Test
void shouldPreserveSeatsWhenAdminSubmitsOutdatedSeatCount() {

    // Admin originally sees 100 available seats
    int outdatedSeatCount = event.getSeatsAvailable();

    // Customer books 20 tickets
    bookingService.bookTickets(
            user.getEmail(),
            event.getId(),
            20
    );

    assertAvailableSeats(80);

    // Admin submits event details with outdated seat count
    eventService.updateEvent(
            event.getId(),
            event.getEventCode(),
            "Updated Music Festival",
            event.getVenue(),
            event.getCategory(),
            event.getEventDateTime(),
            event.getTicketPrice(),
            outdatedSeatCount
    );

    // Booked seats must not be restored
    assertAvailableSeats(80);

    Event updatedEvent = eventRepository
            .findById(event.getId())
            .orElseThrow();

    assertEquals(
            "Updated Music Festival",
            updatedEvent.getName()
    );
}

@Test
void shouldHandleConcurrentEventUpdateAndBooking()
        throws Exception {

    assertAvailableSeats(100);

    runConcurrently(
            () -> eventService.updateEvent(
                    event.getId(),
                    event.getEventCode(),
                    "Updated Event Name",
                    event.getVenue(),
                    event.getCategory(),
                    event.getEventDateTime(),
                    event.getTicketPrice(),
                    100
            ),

            () -> bookingService.bookTickets(
                    user.getEmail(),
                    event.getId(),
                    20
            )
    );

    assertAvailableSeats(80);

    Event updatedEvent = eventRepository
            .findById(event.getId())
            .orElseThrow();

    assertEquals(
            "Updated Event Name",
            updatedEvent.getName()
    );

    List<Booking> bookings =
            bookingRepository.findByEventId(
                    event.getId()
            );

    assertEquals(1, bookings.size());
    assertEquals(20, bookings.get(0).getQuantity());

    assertEquals(
            BookingStatus.CONFIRMED,
            bookings.get(0).getStatus()
    );
}

@Test
void shouldHandleConcurrentEventUpdateAndSeatAddition()
        throws Exception {

    assertAvailableSeats(100);

    runConcurrently(
            () -> eventService.updateEvent(
                    event.getId(),
                    event.getEventCode(),
                    "Updated Event Name",
                    event.getVenue(),
                    event.getCategory(),
                    event.getEventDateTime(),
                    event.getTicketPrice(),
                    100
            ),

            () -> eventService.addSeats(
                    event.getId(),
                    50
            )
    );

    assertAvailableSeats(150);

    Event updatedEvent = eventRepository
            .findById(event.getId())
            .orElseThrow();

    assertEquals(
            "Updated Event Name",
            updatedEvent.getName()
    );
}
}