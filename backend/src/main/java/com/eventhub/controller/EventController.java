package com.eventhub.controller;
import com.eventhub.dto.AddSeatsRequest;
import com.eventhub.dto.EventRequest;
import com.eventhub.dto.EventResponse;
import com.eventhub.model.Event;
import com.eventhub.service.EventService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    // Create a new event
    @PostMapping
    public ResponseEntity<EventResponse> createEvent(
            @RequestBody EventRequest request
    ) {

        Event event = eventService.createEvent(
                request.eventCode(),
                request.name(),
                request.venue(),
                request.category(),
                request.eventDateTime(),
                request.ticketPrice(),
                request.seatsAvailable()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(EventResponse.from(event));
    }

    // Get all events
    @GetMapping
    public ResponseEntity<List<EventResponse>> getAllEvents() {

        List<EventResponse> events = eventService
                .getAllEvents()
                .stream()
                .map(EventResponse::from)
                .toList();

        return ResponseEntity.ok(events);
    }

    // Get event by ID
    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getEventById(
            @PathVariable Long id
    ) {

        Event event = eventService.getEventById(id);

        return ResponseEntity.ok(
                EventResponse.from(event)
        );
    }

    // Search and filter events
    @GetMapping("/search")
    public ResponseEntity<List<EventResponse>> searchEvents(

            @RequestParam(name = "name", required = false)
            String name,

            @RequestParam(name = "venue", required = false)
            String venue,

            @RequestParam(name = "category", required = false)
            String category,

            @RequestParam(name = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(name = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            @RequestParam(name = "minPrice", required = false)
            BigDecimal minPrice,

            @RequestParam(name = "maxPrice", required = false)
            BigDecimal maxPrice
    ) {

        List<EventResponse> events = eventService.searchEvents(
                name,
                venue,
                category,
                startDate,
                endDate,
                minPrice,
                maxPrice
        )
        .stream()
        .map(EventResponse::from)
        .toList();

        return ResponseEntity.ok(events);
    }

    // Update an existing event
    @PutMapping("/{id}")
    public ResponseEntity<EventResponse> updateEvent(
            @PathVariable Long id,
            @RequestBody EventRequest request
    ) {

        Event event = eventService.updateEvent(
                id,
                request.eventCode(),
                request.name(),
                request.venue(),
                request.category(),
                request.eventDateTime(),
                request.ticketPrice(),
                request.seatsAvailable()
        );

        return ResponseEntity.ok(
                EventResponse.from(event)
        );
    }

    // Delete an event
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(
            @PathVariable Long id
    ) {

        eventService.deleteEvent(id);

        return ResponseEntity.noContent().build();
    }
        // Add additional seats to an existing event
    @PostMapping("/{id}/add-seats")
    public ResponseEntity<EventResponse> addSeats(
            @PathVariable Long id,
            @RequestBody AddSeatsRequest request
    ) {

        Event updatedEvent = eventService.addSeats(
                id,
                request.seats()
        );

        return ResponseEntity.ok(
                EventResponse.from(updatedEvent)
        );
    }
}