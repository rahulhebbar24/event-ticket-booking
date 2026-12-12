package com.eventhub.service;

import com.eventhub.exception.BookingNotFoundException;
import com.eventhub.exception.EventNotFoundException;
import com.eventhub.model.Booking;
import com.eventhub.model.BookingStatus;
import com.eventhub.model.Event;
import com.eventhub.model.User;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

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

    // Book tickets for an event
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
        User user = findAuthenticatedUser(email);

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

    // Retrieve authenticated user's booking history
    @Transactional(readOnly = true)
    public List<Booking> getBookingHistory(String email) {

        User user = findAuthenticatedUser(email);

        return bookingRepository.findByUserId(
                user.getId()
        );
    }

    // Retrieve individual booking details
    @Transactional(readOnly = true)
    public Booking getBookingById(
            String email,
            Long bookingId
    ) {

        // Validate booking ID
        if (bookingId == null || bookingId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid booking ID"
            );
        }

        User user = findAuthenticatedUser(email);

        // Find booking
        Booking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow(BookingNotFoundException::new);

        // Verify booking ownership
        if (!user.getId().equals(
                booking.getUser().getId())) {

            throw new BookingNotFoundException();
        }

        return booking;
    }

    // Cancel an existing booking
    @Transactional
    public Booking cancelBooking(
            String email,
            Long bookingId
    ) {

        // Validate booking ID
        if (bookingId == null || bookingId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid booking ID"
            );
        }

        // Find authenticated user
        User user = findAuthenticatedUser(email);

        // Lock booking to prevent concurrent cancellation
        Booking booking = bookingRepository
                .findByIdForUpdate(bookingId)
                .orElseThrow(BookingNotFoundException::new);

        // Verify booking ownership
        if (!user.getId().equals(
                booking.getUser().getId())) {

            throw new BookingNotFoundException();
        }

        // Prevent duplicate cancellation
        if (booking.getStatus() == BookingStatus.CANCELLED) {

            throw new IllegalArgumentException(
                    "Booking is already cancelled"
            );
        }

        // Lock event before restoring seats
        Event event = eventRepository
                .findByIdForUpdate(
                        booking.getEvent().getId()
                )
                .orElseThrow(() ->
                        new EventNotFoundException(
                                booking.getEvent().getId()
                        ));

        // Prevent cancellation after event starts
        if (!event.getEventDateTime()
                .isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Cannot cancel booking after event starts"
            );
        }

        // Restore available seats
        event.restoreSeats(booking.getQuantity());

        // Change booking status to CANCELLED
        booking.cancel();

        // Save cancelled booking
        return bookingRepository.save(booking);
    }

    // Common helper to find authenticated user
    private User findAuthenticatedUser(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "User email is required"
            );
        }

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found"
                        ));
    }
}