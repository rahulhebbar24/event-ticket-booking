package com.eventhub.service;

import com.eventhub.model.Booking;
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
class ConcurrentBookingIntegrationTest {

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

    private User user1;
    private User user2;
    private Event event;

    @BeforeEach
    void setUp() {

        user1 = userRepository.saveAndFlush(
                new User(
                        "First User",
                        UUID.randomUUID() + "@example.com",
                        passwordEncoder.encode("Password123")
                )
        );

        user2 = userRepository.saveAndFlush(
                new User(
                        "Second User",
                        UUID.randomUUID() + "@example.com",
                        passwordEncoder.encode("Password123")
                )
        );

        event = eventRepository.saveAndFlush(
                new Event(
                        "EVT-" + UUID.randomUUID(),
                        "Concurrent Booking Event",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().plusDays(10),
                        new BigDecimal("500.00"),
                        5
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

        if (user1 != null) {
            userRepository.deleteById(user1.getId());
        }

        if (user2 != null) {
            userRepository.deleteById(user2.getId());
        }
    }

    @Test
    void shouldPreventConcurrentOverbooking()
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch readyLatch =
                new CountDownLatch(2);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        try {

            Future<Boolean> firstBooking =
                    executor.submit(() -> {

                        readyLatch.countDown();
                        startLatch.await();

                        return attemptBooking(
                                user1.getEmail(),
                                event.getId(),
                                4
                        );
                    });

            Future<Boolean> secondBooking =
                    executor.submit(() -> {

                        readyLatch.countDown();
                        startLatch.await();

                        return attemptBooking(
                                user2.getEmail(),
                                event.getId(),
                                4
                        );
                    });

            assertTrue(
                    readyLatch.await(
                            10,
                            TimeUnit.SECONDS
                    )
            );

            // Start both booking requests
            startLatch.countDown();

            boolean firstResult = firstBooking.get(
                    15,
                    TimeUnit.SECONDS
            );

            boolean secondResult = secondBooking.get(
                    15,
                    TimeUnit.SECONDS
            );

            int successfulBookings =
                    (firstResult ? 1 : 0)
                    + (secondResult ? 1 : 0);

            // Only one booking should succeed
            assertEquals(1, successfulBookings);

            Event updatedEvent = eventRepository
                    .findById(event.getId())
                    .orElseThrow();

            // Five seats minus four booked seats
            assertEquals(
                    1,
                    updatedEvent.getSeatsAvailable()
            );

            List<Booking> bookings =
                    bookingRepository.findByEventId(
                            event.getId()
                    );

            // Only one booking should exist
            assertEquals(1, bookings.size());

            assertEquals(
                    4,
                    bookings.get(0).getQuantity()
            );

            assertEquals(
                    0,
                    new BigDecimal("2000.00")
                            .compareTo(
                                    bookings.get(0)
                                            .getTotalPrice()
                            )
            );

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

    private boolean attemptBooking(
            String email,
            Long eventId,
            Integer quantity
    ) {

        try {

            bookingService.bookTickets(
                    email,
                    eventId,
                    quantity
            );

            return true;

        } catch (IllegalArgumentException exception) {

            assertEquals(
                    "Insufficient available seats",
                    exception.getMessage()
            );

            return false;
        }
    }
}