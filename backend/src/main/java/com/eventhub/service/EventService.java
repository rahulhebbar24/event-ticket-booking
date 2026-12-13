package com.eventhub.service;

import com.eventhub.exception.EventHasBookingsException;
import com.eventhub.exception.EventNotFoundException;
import com.eventhub.model.Event;
import com.eventhub.repository.BookingRepository;
import com.eventhub.repository.EventRepository;
import com.eventhub.specification.EventSpecification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;

    public EventService(
            EventRepository eventRepository,
            BookingRepository bookingRepository
    ) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
    }

    // Create a new event
    @Transactional
    public Event createEvent(
            String eventCode,
            String name,
            String venue,
            String category,
            LocalDateTime eventDateTime,
            BigDecimal ticketPrice,
            Integer seatsAvailable
    ) {

        validateEventDetails(
                eventCode,
                name,
                venue,
                category,
                eventDateTime,
                ticketPrice,
                seatsAvailable
        );

        if (eventRepository.existsByEventCode(eventCode)) {
            throw new IllegalArgumentException(
                    "Event code already exists"
            );
        }

        Event event = new Event(
                eventCode,
                name,
                venue,
                category,
                eventDateTime,
                ticketPrice,
                seatsAvailable
        );

        return eventRepository.save(event);
    }

    // Retrieve only upcoming events
    @Transactional(readOnly = true)
    public List<Event> getAllEvents() {

        return eventRepository.findByEventDateTimeAfter(
                LocalDateTime.now()
        );
    }

    // Search and filter events
    @Transactional(readOnly = true)
    public List<Event> searchEvents(
            String name,
            String venue,
            String category,
            LocalDateTime startDate,
            LocalDateTime endDate,
            BigDecimal minPrice,
            BigDecimal maxPrice
    ) {

        if (startDate != null && endDate != null
                && startDate.isAfter(endDate)) {

            throw new IllegalArgumentException(
                    "Start date must not be after end date"
            );
        }

        if (minPrice != null
                && minPrice.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Minimum price must not be negative"
            );
        }

        if (maxPrice != null
                && maxPrice.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Maximum price must not be negative"
            );
        }

        if (minPrice != null && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0) {

            throw new IllegalArgumentException(
                    "Minimum price must not exceed maximum price"
            );
        }

        return eventRepository.findAll(
                EventSpecification.filterEvents(
                        name,
                        venue,
                        category,
                        startDate,
                        endDate,
                        minPrice,
                        maxPrice
                )
        );
    }

    // Retrieve an event by ID
    public Event getEventById(Long id) {

        return eventRepository.findById(id)
                .orElseThrow(() ->
                        new EventNotFoundException(id));
    }

    // Update event details while preserving inventory
    @Transactional
    public Event updateEvent(
            Long id,
            String eventCode,
            String name,
            String venue,
            String category,
            LocalDateTime eventDateTime,
            BigDecimal ticketPrice,
            Integer seatsAvailable
    ) {

        Event existingEvent = getEventByIdForUpdate(id);

        validateEventDetails(
                eventCode,
                name,
                venue,
                category,
                eventDateTime,
                ticketPrice,
                seatsAvailable
        );

        if (!existingEvent.getEventCode().equals(eventCode)
                && eventRepository.existsByEventCode(eventCode)) {

            throw new IllegalArgumentException(
                    "Event code already exists"
            );
        }

        // Preserve the latest available seat count
        existingEvent.updateDetails(
                eventCode,
                name,
                venue,
                category,
                eventDateTime,
                ticketPrice,
                existingEvent.getSeatsAvailable()
        );

        return eventRepository.save(existingEvent);
    }

    // Delete an event only when no bookings exist
    @Transactional
    public void deleteEvent(Long id) {

        Event existingEvent = getEventByIdForUpdate(id);

        if (bookingRepository.existsByEventId(id)) {
            throw new EventHasBookingsException();
        }

        eventRepository.delete(existingEvent);
    }

    // Add additional seats to an existing event
    @Transactional
    public Event addSeats(Long id, Integer seats) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid event ID"
            );
        }

        if (seats == null || seats <= 0) {
            throw new IllegalArgumentException(
                    "Number of seats must be positive"
            );
        }

        Event event = getEventByIdForUpdate(id);

        if (seats > Integer.MAX_VALUE
                - event.getSeatsAvailable()) {

            throw new IllegalArgumentException(
                    "Available seat count exceeds maximum limit"
            );
        }

        event.restoreSeats(seats);

        return eventRepository.save(event);
    }

    // Retrieve an event using a pessimistic write lock
    private Event getEventByIdForUpdate(Long id) {

        return eventRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new EventNotFoundException(id));
    }

    // Common validation for creation and update
    private void validateEventDetails(
            String eventCode,
            String name,
            String venue,
            String category,
            LocalDateTime eventDateTime,
            BigDecimal ticketPrice,
            Integer seatsAvailable
    ) {

        if (eventCode == null || eventCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Event code must not be blank"
            );
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Event name must not be blank"
            );
        }

        if (venue == null || venue.isBlank()) {
            throw new IllegalArgumentException(
                    "Venue must not be blank"
            );
        }

        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException(
                    "Category must not be blank"
            );
        }

        if (eventDateTime == null
                || !eventDateTime.isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Event date must be in the future"
            );
        }

        if (ticketPrice == null
                || ticketPrice.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Ticket price must not be negative"
            );
        }

        if (seatsAvailable == null || seatsAvailable < 0) {

            throw new IllegalArgumentException(
                    "Available seats must not be negative"
            );
        }
    }
}