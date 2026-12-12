package com.eventhub.controller;

import com.eventhub.exception.GlobalExceptionHandler;
import com.eventhub.model.Event;
import com.eventhub.service.EventService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EventSearchControllerTest {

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
        when(event.getEventCode()).thenReturn("EVT001");
        when(event.getName()).thenReturn("Music Festival");
        when(event.getVenue()).thenReturn("Bengaluru");
        when(event.getCategory()).thenReturn("Music");

        when(event.getEventDateTime())
                .thenReturn(LocalDateTime.now().plusDays(10));

        when(event.getTicketPrice())
                .thenReturn(new BigDecimal("500.00"));

        when(event.getSeatsAvailable()).thenReturn(100);
    }

    @Test
    void shouldSearchEventsByName() throws Exception {

        when(eventService.searchEvents(
                "music", null, null,
                null, null, null, null
        )).thenReturn(List.of(event));

        mockMvc.perform(get("/api/events/search")
                        .param("name", "music"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name")
                        .value("Music Festival"));
    }

    @Test
    void shouldSearchEventsByVenue() throws Exception {

        when(eventService.searchEvents(
                null, "Bengaluru", null,
                null, null, null, null
        )).thenReturn(List.of(event));

        mockMvc.perform(get("/api/events/search")
                        .param("venue", "Bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].venue")
                        .value("Bengaluru"));
    }

    @Test
    void shouldFilterEventsByCategory() throws Exception {

        when(eventService.searchEvents(
                null, null, "Music",
                null, null, null, null
        )).thenReturn(List.of(event));

        mockMvc.perform(get("/api/events/search")
                        .param("category", "Music"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].category")
                        .value("Music"));
    }

    @Test
    void shouldFilterEventsByPriceRange() throws Exception {

        when(eventService.searchEvents(
                null, null, null,
                null, null,
                new BigDecimal("100"),
                new BigDecimal("1000")
        )).thenReturn(List.of(event));

        mockMvc.perform(get("/api/events/search")
                        .param("minPrice", "100")
                        .param("maxPrice", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ticketPrice")
                        .value(500.00));
    }

    @Test
    void shouldSupportCombinedFilters() throws Exception {

        when(eventService.searchEvents(
                "music", "Bengaluru", "Music",
                null, null,
                new BigDecimal("100"),
                new BigDecimal("1000")
        )).thenReturn(List.of(event));

        mockMvc.perform(get("/api/events/search")
                        .param("name", "music")
                        .param("venue", "Bengaluru")
                        .param("category", "Music")
                        .param("minPrice", "100")
                        .param("maxPrice", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldReturnEmptyListWhenNoEventsMatch()
            throws Exception {

        when(eventService.searchEvents(
                "unknown", null, null,
                null, null, null, null
        )).thenReturn(List.of());

        mockMvc.perform(get("/api/events/search")
                        .param("name", "unknown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldReturnAllEventsWhenNoFiltersProvided()
            throws Exception {

        when(eventService.searchEvents(
                null, null, null,
                null, null, null, null
        )).thenReturn(List.of(event));

        mockMvc.perform(get("/api/events/search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldReturnBadRequestForInvalidPriceRange()
            throws Exception {

        when(eventService.searchEvents(
                null, null, null,
                null, null,
                new BigDecimal("1000"),
                new BigDecimal("100")
        )).thenThrow(new IllegalArgumentException(
                "Invalid price range"
        ));

        mockMvc.perform(get("/api/events/search")
                        .param("minPrice", "1000")
                        .param("maxPrice", "100"))
                .andExpect(status().isBadRequest());
    }
}