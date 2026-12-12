package com.eventhub.dto;

import com.eventhub.model.Booking;
import com.eventhub.model.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long eventId,
        String eventName,
        Integer quantity,
        BigDecimal totalPrice,
        LocalDateTime bookingDateTime,
        BookingStatus status
) {

    public static BookingResponse from(Booking booking) {

        return new BookingResponse(
                booking.getId(),
                booking.getEvent().getId(),
                booking.getEvent().getName(),
                booking.getQuantity(),
                booking.getTotalPrice(),
                booking.getBookingDateTime(),
                booking.getStatus()
        );
    }
}