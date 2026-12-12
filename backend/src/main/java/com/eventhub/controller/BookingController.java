package com.eventhub.controller;

import com.eventhub.dto.BookingRequest;
import com.eventhub.dto.BookingResponse;
import com.eventhub.model.Booking;
import com.eventhub.service.BookingService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Book tickets for an event
    @PostMapping
    public ResponseEntity<BookingResponse> bookTickets(
            @RequestBody BookingRequest request,
            Principal principal
    ) {

        // Reject unauthenticated requests
        if (principal == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        // Get authenticated user's email
        String email = principal.getName();

        // Create booking
        Booking booking = bookingService.bookTickets(
                email,
                request.eventId(),
                request.quantity()
        );

        // Return booking confirmation
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(BookingResponse.from(booking));
    }
}