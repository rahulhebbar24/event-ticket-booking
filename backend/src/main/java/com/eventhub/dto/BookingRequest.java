package com.eventhub.dto;

public record BookingRequest(
        Long eventId,
        Integer quantity
) {
}