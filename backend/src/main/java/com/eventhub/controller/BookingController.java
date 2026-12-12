package com.eventhub.controller;

import com.eventhub.dto.BookingRequest;
import com.eventhub.dto.EventBookingRequest;
import com.eventhub.dto.BookingResponse;
import com.eventhub.model.Booking;
import com.eventhub.service.BookingService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Existing booking endpoint
    @PostMapping("/bookings")
    public ResponseEntity<BookingResponse> bookTickets(
            @RequestBody BookingRequest request,
            Principal principal
    ) {

        if (principal == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        Booking booking = bookingService.bookTickets(
                principal.getName(),
                request.eventId(),
                request.quantity()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(BookingResponse.from(booking));
    }

    // Assessment booking endpoint
    @PostMapping("/events/{id}/book")
    public ResponseEntity<BookingResponse> bookEventTickets(
            @PathVariable Long id,
            @RequestBody EventBookingRequest request,
            Principal principal
    ) {

        if (principal == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        Booking booking = bookingService.bookTickets(
                principal.getName(),
                id,
                request.tickets()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(BookingResponse.from(booking));
    }

    // Retrieve authenticated user's booking history
    @GetMapping({
            "/bookings",
            "/bookings/me"
    })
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
    @GetMapping("/bookings/{id}")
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

    // Support POST and PATCH cancellation endpoints
    @RequestMapping(
            value = "/bookings/{id}/cancel",
            method = {
                    RequestMethod.POST,
                    RequestMethod.PATCH
            }
    )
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