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
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EventControllerTest {

    private MockMvc mockMvc;
    private EventService eventService;
    private Event event;
    private LocalDateTime eventDateTime;
    private String requestBody;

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

        eventDateTime = LocalDateTime.now()
                .plusDays(10)
                .withNano(0);

        event = mock(Event.class);

        when(event.getId()).thenReturn(1L);
        when(event.getEventCode()).thenReturn("EVT001");
        when(event.getName()).thenReturn("Music Festival");
        when(event.getVenue()).thenReturn("Bengaluru");
        when(event.getCategory()).thenReturn("Music");
        when(event.getEventDateTime()).thenReturn(eventDateTime);
        when(event.getTicketPrice())
                .thenReturn(new BigDecimal("500.00"));
        when(event.getSeatsAvailable()).thenReturn(100);

        requestBody = """
                {
                    "eventCode": "EVT001",
                    "name": "Music Festival",
                    "venue": "Bengaluru",
                    "category": "Music",
                    "eventDateTime": "%s",
                    "ticketPrice": 500.00,
                    "seatsAvailable": 100
                }
                """.formatted(eventDateTime);
    }

    @Test
    void shouldCreateEventSuccessfully() throws Exception {

        when(eventService.createEvent(
                eq("EVT001"),
                eq("Music Festival"),
                eq("Bengaluru"),
                eq("Music"),
                eq(eventDateTime),
                any(BigDecimal.class),
                eq(100)
        )).thenReturn(event);

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.eventCode").value("EVT001"))
                .andExpect(jsonPath("$.name").value("Music Festival"))
                .andExpect(jsonPath("$.seatsAvailable").value(100));
    }

    @Test
    void shouldReturnAllEvents() throws Exception {

        when(eventService.getAllEvents())
                .thenReturn(List.of(event));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].eventCode")
                        .value("EVT001"));
    }

    @Test
    void shouldReturnEmptyListWhenNoEventsExist()
            throws Exception {

        when(eventService.getAllEvents())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldReturnEventById() throws Exception {

        when(eventService.getEventById(1L))
                .thenReturn(event);

        mockMvc.perform(get("/api/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Music Festival"));
    }

   @Test
void shouldReturnNotFoundWhenEventDoesNotExist()
        throws Exception {

    when(eventService.getEventById(99L))
            .thenThrow(new EventNotFoundException(99L));

    mockMvc.perform(get("/api/events/99"))
            .andExpect(status().isNotFound());

    verify(eventService).getEventById(99L);
}

    @Test
    void shouldUpdateEventSuccessfully() throws Exception {

        when(eventService.updateEvent(
                eq(1L),
                eq("EVT001"),
                eq("Music Festival"),
                eq("Bengaluru"),
                eq("Music"),
                eq(eventDateTime),
                any(BigDecimal.class),
                eq(100)
        )).thenReturn(event);

        mockMvc.perform(put("/api/events/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.eventCode")
                        .value("EVT001"));
    }

    @Test
    void shouldDeleteEventSuccessfully() throws Exception {

        mockMvc.perform(delete("/api/events/1"))
                .andExpect(status().isNoContent());

        verify(eventService).deleteEvent(1L);
    }

    @Test
    void shouldReturnBadRequestForInvalidEvent()
            throws Exception {

        when(eventService.createEvent(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                any(LocalDateTime.class),
                any(BigDecimal.class),
                anyInt()
        )).thenThrow(new IllegalArgumentException(
                "Invalid event details"
        ));

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }
}