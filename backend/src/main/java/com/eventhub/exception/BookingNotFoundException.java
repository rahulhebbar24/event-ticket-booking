package com.eventhub.exception;

public class BookingNotFoundException
        extends IllegalArgumentException {

    public BookingNotFoundException() {
        super("Booking not found");
    }
}