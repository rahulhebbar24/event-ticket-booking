package com.eventhub.controller;

import com.eventhub.dto.BookingRequest;
import com.eventhub.dto.BookingResponse;
import com.eventhub.model.Booking;
import com.eventhub.service.BookingService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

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

        if (principal == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        String email = principal.getName();

        Booking booking = bookingService.bookTickets(
                email,
                request.eventId(),
                request.quantity()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(BookingResponse.from(booking));
    }

    // Retrieve authenticated user's booking history
    @GetMapping
    public ResponseEntity<List<BookingResponse>> getBookingHistory(
            Principal principal
    ) {

        if (principal == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        List<BookingResponse> bookings = bookingService
                .getBookingHistory(principal.getName())
                .stream()
                .map(BookingResponse::from)
                .toList();

        return ResponseEntity.ok(bookings);
    }

    // Retrieve a specific booking belonging to the user
    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBookingById(
            @PathVariable Long id,
            Principal principal
    ) {

        if (principal == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        Booking booking = bookingService.getBookingById(
                principal.getName(),
                id
        );

        return ResponseEntity.ok(
                BookingResponse.from(booking)
        );
    }

    // Cancel an existing booking
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long id,
            Principal principal
    ) {

        if (principal == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        Booking booking = bookingService.cancelBooking(
                principal.getName(),
                id
        );

        return ResponseEntity.ok(
                BookingResponse.from(booking)
        );
    }
}