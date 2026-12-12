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
class ConcurrentCancellationIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User user;
    private Event event;
    private Long bookingId;

    @BeforeEach
    void setUp() {

        user = userRepository.saveAndFlush(
                new User(
                        "Cancellation User",
                        UUID.randomUUID() + "@example.com",
                        passwordEncoder.encode("Password123")
                )
        );

        event = eventRepository.saveAndFlush(
                new Event(
                        "EVT-" + UUID.randomUUID(),
                        "Concurrent Cancellation Event",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().plusDays(10),
                        new BigDecimal("500.00"),
                        100
                )
        );

        Booking booking = bookingService.bookTickets(
                user.getEmail(),
                event.getId(),
                5
        );

        bookingId = booking.getId();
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

    @Test
    void shouldPreventConcurrentDuplicateCancellation()
            throws Exception {

        assertEquals(
                95,
                eventRepository.findById(event.getId())
                        .orElseThrow()
                        .getSeatsAvailable()
        );

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch readyLatch =
                new CountDownLatch(2);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        try {

            Future<Boolean> firstCancellation =
                    executor.submit(() -> {

                        readyLatch.countDown();
                        startLatch.await();

                        return attemptCancellation();
                    });

            Future<Boolean> secondCancellation =
                    executor.submit(() -> {

                        readyLatch.countDown();
                        startLatch.await();

                        return attemptCancellation();
                    });

            assertTrue(
                    readyLatch.await(
                            10,
                            TimeUnit.SECONDS
                    )
            );

            startLatch.countDown();

            boolean firstResult = firstCancellation.get(
                    15,
                    TimeUnit.SECONDS
            );

            boolean secondResult = secondCancellation.get(
                    15,
                    TimeUnit.SECONDS
            );

            int successfulCancellations =
                    (firstResult ? 1 : 0)
                    + (secondResult ? 1 : 0);

            // Only one cancellation should succeed
            assertEquals(1, successfulCancellations);

            Event updatedEvent = eventRepository
                    .findById(event.getId())
                    .orElseThrow();

            // Seats must be restored only once
            assertEquals(
                    100,
                    updatedEvent.getSeatsAvailable()
            );

            Booking updatedBooking = bookingRepository
                    .findById(bookingId)
                    .orElseThrow();

            assertEquals(
                    BookingStatus.CANCELLED,
                    updatedBooking.getStatus()
            );

            List<Booking> bookings =
                    bookingRepository.findByEventId(
                            event.getId()
                    );

            // Cancelled booking remains in history
            assertEquals(1, bookings.size());

        } finally {

            startLatch.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            20,
                            TimeUnit.SECONDS
                    )
            );
        }
    }

    private boolean attemptCancellation() {

        try {

            bookingService.cancelBooking(
                    user.getEmail(),
                    bookingId
            );

            return true;

        } catch (IllegalArgumentException exception) {

            assertEquals(
                    "Booking is already cancelled",
                    exception.getMessage()
            );

            return false;
        }
    }
}