package com.eventhub.controller;

import com.eventhub.dto.EventRequest;
import com.eventhub.dto.EventResponse;
import com.eventhub.model.Event;
import com.eventhub.service.EventService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
}