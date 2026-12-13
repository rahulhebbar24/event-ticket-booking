
package com.eventhub.service;

import com.eventhub.model.Event;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.BookingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class EventSearchServiceTest {

    private EventRepository eventRepository;
    private EventService eventService;

    private Event musicEvent;
    private Event sportsEvent;
    private Event techEvent;

    @BeforeEach
    void setUp() {

        eventRepository = mock(EventRepository.class);
        eventService = new EventService(eventRepository, mock(BookingRepository.class));

        musicEvent = new Event(
                "EVT001",
                "Music Festival",
                "Bengaluru",
                "Music",
                LocalDateTime.now().plusDays(5),
                new BigDecimal("500"),
                100
        );

        sportsEvent = new Event(
                "EVT002",
                "Cricket Tournament",
                "Mysuru",
                "Sports",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("1000"),
                200
        );

        techEvent = new Event(
                "EVT003",
                "Tech Conference",
                "Bengaluru",
                "Technology",
                LocalDateTime.now().plusDays(15),
                new BigDecimal("2000"),
                50
        );
    }

    private void mockSearchResults(List<Event> events) {

        when(eventRepository.findAll(
                org.mockito.ArgumentMatchers
                        .<Specification<Event>>any()
        )).thenReturn(events);
    }

    @Test
    void shouldReturnAllEventsWhenNoFiltersProvided() {

        mockSearchResults(List.of(
                musicEvent, sportsEvent, techEvent
        ));

        List<Event> events = eventService.searchEvents(
                null, null, null,
                null, null, null, null
        );

        assertEquals(3, events.size());
    }

    @Test
    void shouldSearchEventsByName() {

        mockSearchResults(List.of(musicEvent));

        List<Event> events = eventService.searchEvents(
                "music", null, null,
                null, null, null, null
        );

        assertEquals(1, events.size());
        assertEquals("Music Festival",
                events.get(0).getName());
    }

    @Test
    void shouldFilterEventsByVenue() {

        mockSearchResults(List.of(musicEvent, techEvent));

        List<Event> events = eventService.searchEvents(
                null, "Bengaluru", null,
                null, null, null, null
        );

        assertEquals(2, events.size());
    }

    @Test
    void shouldFilterEventsByCategory() {

        mockSearchResults(List.of(sportsEvent));

        List<Event> events = eventService.searchEvents(
                null, null, "Sports",
                null, null, null, null
        );

        assertEquals(1, events.size());
        assertEquals("Cricket Tournament",
                events.get(0).getName());
    }

    @Test
    void shouldFilterEventsByDateRange() {

        mockSearchResults(List.of(musicEvent, sportsEvent));

        List<Event> events = eventService.searchEvents(
                null, null, null,
                LocalDateTime.now().plusDays(4),
                LocalDateTime.now().plusDays(11),
                null, null
        );

        assertEquals(2, events.size());
    }

    @Test
    void shouldFilterEventsByPriceRange() {

        mockSearchResults(List.of(musicEvent, sportsEvent));

        List<Event> events = eventService.searchEvents(
                null, null, null,
                null, null,
                new BigDecimal("500"),
                new BigDecimal("1000")
        );

        assertEquals(2, events.size());
    }

    @Test
    void shouldSupportCombinedFilters() {

        mockSearchResults(List.of(musicEvent));

        List<Event> events = eventService.searchEvents(
                null, "Bengaluru", "Music",
                null, null,
                new BigDecimal("100"),
                new BigDecimal("600")
        );

        assertEquals(1, events.size());
        assertEquals("Music Festival",
                events.get(0).getName());
    }

    @Test
    void shouldReturnEmptyListWhenNoEventsMatch() {

        mockSearchResults(List.of());

        List<Event> events = eventService.searchEvents(
                "Unknown Event", null, null,
                null, null, null, null
        );

        assertTrue(events.isEmpty());
    }

    @Test
    void shouldRejectInvalidPriceRange() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.searchEvents(
                        null, null, null,
                        null, null,
                        new BigDecimal("2000"),
                        new BigDecimal("500")
                )
        );

        verifyNoInteractions(eventRepository);
    }

    @Test
    void shouldRejectInvalidDateRange() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.searchEvents(
                        null, null, null,
                        LocalDateTime.now().plusDays(10),
                        LocalDateTime.now().plusDays(5),
                        null, null
                )
        );

        verifyNoInteractions(eventRepository);
    }

    @Test
    void shouldRejectNegativeMinimumPrice() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.searchEvents(
                        null, null, null,
                        null, null,
                        new BigDecimal("-100"),
                        null
                )
        );

        verifyNoInteractions(eventRepository);
    }

    @Test
    void shouldRejectNegativeMaximumPrice() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.searchEvents(
                        null, null, null,
                        null, null,
                        null,
                        new BigDecimal("-100")
                )
        );

        verifyNoInteractions(eventRepository);
    }

    @Test
    void shouldUseDatabaseSpecificationForSearch() {

        mockSearchResults(List.of(musicEvent));

        eventService.searchEvents(
                "music", null, null,
                null, null, null, null
        );

        verify(eventRepository).findAll(
                org.mockito.ArgumentMatchers
                        .<Specification<Event>>any()
        );

        verify(eventRepository, never()).findAll();
    }
}
