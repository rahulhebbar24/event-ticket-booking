package com.eventhub.service;

import com.eventhub.exception.EventNotFoundException;
import com.eventhub.model.Event;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.BookingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class EventUpdateDeleteServiceTest {

    private EventRepository eventRepository;
    private EventService eventService;
    private Event existingEvent;

    @BeforeEach
    void setUp() {

        eventRepository = mock(EventRepository.class);
        eventService = new EventService(eventRepository, mock(BookingRepository.class));

        existingEvent = new Event(
                "EVT001",
                "Music Festival",
                "Bengaluru",
                "Music",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("500.00"),
                100
        );
    }

    @Test
    void shouldUpdateEventSuccessfully() {

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(existingEvent));

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        LocalDateTime newDate =
                LocalDateTime.now().plusDays(20);

        Event updatedEvent = eventService.updateEvent(
                1L,
                "EVT001",
                "Updated Music Festival",
                "Mysuru",
                "Entertainment",
                newDate,
                new BigDecimal("750.00"),
                150
        );

        assertNotNull(updatedEvent);
        assertSame(existingEvent, updatedEvent);

        assertEquals("EVT001",
                updatedEvent.getEventCode());

        assertEquals("Updated Music Festival",
                updatedEvent.getName());

        assertEquals("Mysuru",
                updatedEvent.getVenue());

        assertEquals("Entertainment",
                updatedEvent.getCategory());

        assertEquals(newDate,
                updatedEvent.getEventDateTime());

        assertEquals(new BigDecimal("750.00"),
                updatedEvent.getTicketPrice());

        // Event editing must preserve existing seat inventory
        assertEquals(100,
                updatedEvent.getSeatsAvailable());

        verify(eventRepository).save(existingEvent);
    }

    @Test
    void shouldRejectUpdateWhenEventDoesNotExist() {

        when(eventRepository.findByIdForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.updateEvent(
                        99L,
                        "EVT001",
                        "Updated Event",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().plusDays(10),
                        new BigDecimal("500.00"),
                        100
                )
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    @Test
    void shouldRejectUpdateWithBlankName() {

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(existingEvent));

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.updateEvent(
                        1L,
                        "EVT001",
                        "",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().plusDays(10),
                        new BigDecimal("500.00"),
                        100
                )
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    @Test
    void shouldRejectUpdateWithNegativePrice() {

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(existingEvent));

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.updateEvent(
                        1L,
                        "EVT001",
                        "Music Festival",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().plusDays(10),
                        new BigDecimal("-100.00"),
                        100
                )
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    @Test
    void shouldRejectUpdateWithNegativeSeats() {

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(existingEvent));

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.updateEvent(
                        1L,
                        "EVT001",
                        "Music Festival",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().plusDays(10),
                        new BigDecimal("500.00"),
                        -10
                )
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    @Test
    void shouldRejectUpdateWithDuplicateEventCode() {

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(existingEvent));

        when(eventRepository.existsByEventCode("EVT002"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.updateEvent(
                        1L,
                        "EVT002",
                        "Music Festival",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().plusDays(10),
                        new BigDecimal("500.00"),
                        100
                )
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    @Test
    void shouldDeleteEventSuccessfully() {

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(existingEvent));

        eventService.deleteEvent(1L);

        verify(eventRepository).delete(existingEvent);
    }

    @Test
    void shouldRejectDeleteWhenEventDoesNotExist() {

        when(eventRepository.findByIdForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.deleteEvent(99L)
        );

        verify(eventRepository, never())
                .delete(any(Event.class));
    }
}