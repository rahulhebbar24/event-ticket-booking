package com.eventhub.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
        String eventCode,
        String name,
        String venue,
        String category,
        LocalDateTime eventDateTime,
        BigDecimal ticketPrice,
        Integer seatsAvailable
) {
}