package com.eventhub.service;

import com.eventhub.exception.EventNotFoundException;
import com.eventhub.model.Booking;
import com.eventhub.model.Event;
import com.eventhub.model.User;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    public BookingService(
            BookingRepository bookingRepository,
            EventRepository eventRepository,
            UserRepository userRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Booking bookTickets(
            String email,
            Long eventId,
            Integer quantity
    ) {

        // Validate ticket quantity
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Ticket quantity must be positive"
            );
        }

        // Validate user email
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "User email is required"
            );
        }

        // Validate event ID
        if (eventId == null || eventId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid event ID"
            );
        }

        // Find authenticated user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"
                        ));

        // Lock event to prevent concurrent overbooking
        Event event = eventRepository
                .findByIdForUpdate(eventId)
                .orElseThrow(() ->
                        new EventNotFoundException(eventId));

        // Prevent booking for past events
        if (!event.getEventDateTime()
                .isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Cannot book tickets for past events"
            );
        }

        // Check available seats
        if (quantity > event.getSeatsAvailable()) {
            throw new IllegalArgumentException(
                    "Insufficient available seats"
            );
        }

        // Reduce available seats
        event.reduceSeats(quantity);

        // Create confirmed booking
        Booking booking = new Booking(
                user,
                event,
                quantity
        );

        // Save booking
        return bookingRepository.save(booking);
    }
}