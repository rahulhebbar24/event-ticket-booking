package com.eventhub.exception;

import com.eventhub.dto.ErrorResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {

        exceptionHandler = new GlobalExceptionHandler();
    }

    // Return meaningful business validation messages

    @ParameterizedTest
    @ValueSource(strings = {
            "Event code already exists",
            "Ticket quantity must be positive",
            "Insufficient available seats",
            "Cannot book tickets for past events",
            "Booking is already cancelled",
            "Cannot cancel booking after event starts",
            "Number of seats must be positive",
            "Available seat count exceeds maximum limit",
            "Invalid event ID",
            "Invalid booking ID"
    })
    void shouldReturnMeaningfulValidationMessage(
            String message
    ) {

        IllegalArgumentException exception =
                new IllegalArgumentException(message);

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleInvalidInput(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                message,
                response.getBody().message()
        );
    }

    // Return fallback message when message is null

    @Test
    void shouldReturnFallbackMessageWhenMessageIsNull() {

        IllegalArgumentException exception =
                new IllegalArgumentException();

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleInvalidInput(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Invalid input details",
                response.getBody().message()
        );
    }

    // Return fallback message when message is blank

    @Test
    void shouldReturnFallbackMessageWhenMessageIsBlank() {

        IllegalArgumentException exception =
                new IllegalArgumentException("   ");

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleInvalidInput(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Invalid input details",
                response.getBody().message()
        );
    }

    // Do not expose unexpected internal error details

    @Test
    void shouldNotExposeUnexpectedInternalErrorDetails() {

        IllegalArgumentException exception =
                new IllegalArgumentException(
                        "Internal database configuration error"
                );

        ResponseEntity<ErrorResponse> response =
                exceptionHandler.handleInvalidInput(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Invalid input details",
                response.getBody().message()
        );
    }
}