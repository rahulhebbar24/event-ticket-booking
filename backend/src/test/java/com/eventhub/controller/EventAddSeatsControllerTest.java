package com.eventhub.controller;

import com.eventhub.exception.EventNotFoundException;
import com.eventhub.exception.GlobalExceptionHandler;
import com.eventhub.model.Event;
import com.eventhub.service.EventService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EventAddSeatsControllerTest {

    private MockMvc mockMvc;
    private EventService eventService;
    private Event event;

    @BeforeEach
    void setUp() {

        eventService = mock(EventService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new EventController(eventService)
                )
                .setControllerAdvice(
                        new GlobalExceptionHandler()
                )
                .build();

        event = mock(Event.class);

        when(event.getId()).thenReturn(1L);

        when(event.getEventCode())
                .thenReturn("EVT001");

        when(event.getName())
                .thenReturn("Music Festival");

        when(event.getVenue())
                .thenReturn("Bengaluru");

        when(event.getCategory())
                .thenReturn("Music");

        when(event.getEventDateTime())
                .thenReturn(
                        LocalDateTime.now()
                                .plusDays(10)
                                .withNano(0)
                );

        when(event.getTicketPrice())
                .thenReturn(new BigDecimal("500.00"));

        when(event.getSeatsAvailable())
                .thenReturn(150);
    }

    // Test 1: Successfully add seats
    @Test
    void shouldAddSeatsSuccessfully() throws Exception {

        when(eventService.addSeats(1L, 50))
                .thenReturn(event);

        mockMvc.perform(
                        post("/api/events/1/add-seats")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "seats": 50
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(
                        jsonPath("$.seatsAvailable")
                                .value(150)
                );

        verify(eventService).addSeats(1L, 50);
    }

    // Test 2: Return complete updated event details
    @Test
    void shouldReturnUpdatedEventDetails()
            throws Exception {

        when(eventService.addSeats(1L, 50))
                .thenReturn(event);

        mockMvc.perform(
                        post("/api/events/1/add-seats")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "seats": 50
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.eventCode")
                                .value("EVT001")
                )
                .andExpect(
                        jsonPath("$.name")
                                .value("Music Festival")
                )
                .andExpect(
                        jsonPath("$.venue")
                                .value("Bengaluru")
                )
                .andExpect(
                        jsonPath("$.category")
                                .value("Music")
                )
                .andExpect(
                        jsonPath("$.ticketPrice")
                                .value(500.00)
                )
                .andExpect(
                        jsonPath("$.seatsAvailable")
                                .value(150)
                );
    }

    // Test 3: Reject zero seats
    @Test
    void shouldRejectZeroSeats() throws Exception {

        when(eventService.addSeats(1L, 0))
                .thenThrow(
                        new IllegalArgumentException(
                                "Number of seats must be positive"
                        )
                );

        mockMvc.perform(
                        post("/api/events/1/add-seats")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "seats": 0
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());
    }

    // Test 4: Reject negative seats
    @Test
    void shouldRejectNegativeSeats() throws Exception {

        when(eventService.addSeats(1L, -10))
                .thenThrow(
                        new IllegalArgumentException(
                                "Number of seats must be positive"
                        )
                );

        mockMvc.perform(
                        post("/api/events/1/add-seats")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "seats": -10
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());
    }

    // Test 5: Reject null seats
    @Test
    void shouldRejectNullSeats() throws Exception {

        when(eventService.addSeats(1L, null))
                .thenThrow(
                        new IllegalArgumentException(
                                "Number of seats must be positive"
                        )
                );

        mockMvc.perform(
                        post("/api/events/1/add-seats")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "seats": null
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());
    }

    // Test 6: Reject missing seats field
    @Test
    void shouldRejectMissingSeats() throws Exception {

        when(eventService.addSeats(1L, null))
                .thenThrow(
                        new IllegalArgumentException(
                                "Number of seats must be positive"
                        )
                );

        mockMvc.perform(
                        post("/api/events/1/add-seats")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("{}")
                )
                .andExpect(status().isBadRequest());
    }

    // Test 7: Return 404 for nonexistent event
    @Test
    void shouldReturnNotFoundForMissingEvent()
            throws Exception {

        when(eventService.addSeats(999L, 50))
                .thenThrow(
                        new EventNotFoundException(999L)
                );

        mockMvc.perform(
                        post("/api/events/999/add-seats")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "seats": 50
                                        }
                                        """)
                )
                .andExpect(status().isNotFound());

        verify(eventService).addSeats(999L, 50);
    }

    // Test 8: Reject seat count overflow
    @Test
    void shouldRejectSeatCountOverflow()
            throws Exception {

        when(eventService.addSeats(
                1L,
                Integer.MAX_VALUE
        )).thenThrow(
                new IllegalArgumentException(
                        "Available seat count exceeds maximum limit"
                )
        );

        mockMvc.perform(
                        post("/api/events/1/add-seats")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                            "seats": 2147483647
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());
    }
}