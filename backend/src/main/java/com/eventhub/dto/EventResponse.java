package com.eventhub.dto;

import com.eventhub.model.Event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String eventCode,
        String name,
        String venue,
        String category,
        LocalDateTime eventDateTime,
        BigDecimal ticketPrice,
        Integer seatsAvailable
) {

    public static EventResponse from(Event event) {

        return new EventResponse(
                event.getId(),
                event.getEventCode(),
                event.getName(),
                event.getVenue(),
                event.getCategory(),
                event.getEventDateTime(),
                event.getTicketPrice(),
                event.getSeatsAvailable()
        );
    }
}