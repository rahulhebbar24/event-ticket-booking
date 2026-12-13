package com.eventhub.exception;

public class EventHasBookingsException extends RuntimeException {

    public EventHasBookingsException() {
        super("Cannot delete an event with existing bookings");
    }
}