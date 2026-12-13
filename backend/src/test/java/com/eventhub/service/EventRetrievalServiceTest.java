package com.eventhub.service;

import com.eventhub.model.Event;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.BookingRepository;
import com.eventhub.exception.EventNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class EventRetrievalServiceTest {

    private EventRepository eventRepository;
    private EventService eventService;
    private Event event;

    @BeforeEach
    void setUp() {

        eventRepository = mock(EventRepository.class);

        eventService = new EventService(eventRepository, mock(BookingRepository.class));

        event = new Event(
                "EVT001",
                "Music Concert",
                "Bengaluru",
                "Music",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("500.00"),
                100
        );
    }

    @Test
    void shouldReturnUpcomingEvents() {

        when(eventRepository.findByEventDateTimeAfter(
                any(LocalDateTime.class)
        )).thenReturn(List.of(event));

        List<Event> events = eventService.getAllEvents();

        assertEquals(1, events.size());

        assertEquals(
                "EVT001",
                events.get(0).getEventCode()
        );

        verify(eventRepository)
                .findByEventDateTimeAfter(
                        any(LocalDateTime.class)
                );

        verify(eventRepository, never()).findAll();
    }

    @Test
    void shouldReturnEmptyListWhenNoUpcomingEventsExist() {

        when(eventRepository.findByEventDateTimeAfter(
                any(LocalDateTime.class)
        )).thenReturn(List.of());

        List<Event> events = eventService.getAllEvents();

        assertNotNull(events);
        assertTrue(events.isEmpty());

        verify(eventRepository)
                .findByEventDateTimeAfter(
                        any(LocalDateTime.class)
                );

        verify(eventRepository, never()).findAll();
    }

    @Test
    void shouldReturnEventById() {

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        Event result = eventService.getEventById(1L);

        assertNotNull(result);
        assertEquals("Music Concert", result.getName());

        verify(eventRepository).findById(1L);
    }

    @Test
    void shouldThrowExceptionWhenEventDoesNotExist() {

        when(eventRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.getEventById(999L)
        );
    }
}