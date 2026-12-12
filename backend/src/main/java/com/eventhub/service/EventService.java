package com.eventhub.service;

import com.eventhub.exception.EventNotFoundException;
import com.eventhub.model.Event;
import com.eventhub.repository.EventRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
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

    // Retrieve all events
    public List<Event> getAllEvents() {
        return eventRepository.findAll();
    }

    // Retrieve an event by ID
    public Event getEventById(Long id) {

        return eventRepository.findById(id)
                .orElseThrow(() ->
                        new EventNotFoundException(id));
    }

    // Update an existing event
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

        Event existingEvent = getEventById(id);

        validateEventDetails(
                eventCode,
                name,
                venue,
                category,
                eventDateTime,
                ticketPrice,
                seatsAvailable
        );

        // Check uniqueness only if the event code changes
        if (!existingEvent.getEventCode().equals(eventCode)
                && eventRepository.existsByEventCode(eventCode)) {

            throw new IllegalArgumentException(
                    "Event code already exists"
            );
        }

        existingEvent.updateDetails(
                eventCode,
                name,
                venue,
                category,
                eventDateTime,
                ticketPrice,
                seatsAvailable
        );

        return eventRepository.save(existingEvent);
    }

    // Delete an existing event
    @Transactional
    public void deleteEvent(Long id) {

        Event existingEvent = getEventById(id);

        eventRepository.delete(existingEvent);
    }

    // Common validation for event creation and update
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

        if (eventDateTime == null ||
                !eventDateTime.isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Event date must be in the future"
            );
        }

        if (ticketPrice == null ||
                ticketPrice.compareTo(BigDecimal.ZERO) < 0) {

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