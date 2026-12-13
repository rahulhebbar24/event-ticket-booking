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

class EventUpdateLockingTest {

    private EventRepository eventRepository;
    private EventService eventService;
    private Event existingEvent;
    private LocalDateTime eventDateTime;

    @BeforeEach
    void setUp() {

        eventRepository = mock(EventRepository.class);

        eventService = new EventService(eventRepository, mock(BookingRepository.class));

        eventDateTime = LocalDateTime.now().plusDays(10);

        existingEvent = new Event(
                "EVT001",
                "Music Festival",
                "Bengaluru",
                "Music",
                eventDateTime,
                new BigDecimal("500.00"),
                100
        );
    }

    @Test
    void shouldAcquireWriteLockBeforeUpdatingEvent() {

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(existingEvent));

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        Event updatedEvent = eventService.updateEvent(
                1L,
                "EVT001",
                "Updated Music Festival",
                "Bengaluru",
                "Music",
                eventDateTime,
                new BigDecimal("500.00"),
                100
        );

        assertNotNull(updatedEvent);

        assertEquals(
                "Updated Music Festival",
                updatedEvent.getName()
        );

        verify(eventRepository).findByIdForUpdate(1L);

        verify(eventRepository, never()).findById(1L);

        verify(eventRepository).save(existingEvent);
    }

    @Test
    void shouldAcquireWriteLockBeforeDeletingEvent() {

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(existingEvent));

        eventService.deleteEvent(1L);

        verify(eventRepository).findByIdForUpdate(1L);

        verify(eventRepository, never()).findById(1L);

        verify(eventRepository).delete(existingEvent);
    }

    @Test
    void shouldRejectUpdateWhenLockedEventDoesNotExist() {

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
                        eventDateTime,
                        new BigDecimal("500.00"),
                        100
                )
        );

        verify(eventRepository).findByIdForUpdate(99L);

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    @Test
    void shouldRejectDeleteWhenLockedEventDoesNotExist() {

        when(eventRepository.findByIdForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.deleteEvent(99L)
        );

        verify(eventRepository).findByIdForUpdate(99L);

        verify(eventRepository, never())
                .delete(any(Event.class));
    }
}