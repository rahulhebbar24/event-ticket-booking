package com.eventhub.service;

import com.eventhub.exception.EventNotFoundException;
import com.eventhub.model.Event;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.BookingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventAddSeatsServiceTest {

    private EventRepository eventRepository;
    private EventService eventService;
    private Event event;

    @BeforeEach
    void setUp() {

        eventRepository = mock(EventRepository.class);

        eventService = new EventService(eventRepository, mock(BookingRepository.class));

        event = new Event(
                "EVT001",
                "Music Festival",
                "Bengaluru",
                "Music",
                LocalDateTime.now().plusDays(10),
                new BigDecimal("500.00"),
                100
        );

        ReflectionTestUtils.setField(event, "id", 1L);

        when(eventRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(event));

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }

    // Test 1: Successfully add seats
    @Test
    void shouldAddSeatsSuccessfully() {

        Event updatedEvent = eventService.addSeats(
                1L,
                50
        );

        assertNotNull(updatedEvent);

        assertEquals(
                150,
                updatedEvent.getSeatsAvailable()
        );

        verify(eventRepository).save(event);
    }

    // Test 2: Add seats to a sold-out event
    @Test
    void shouldAddSeatsToSoldOutEvent() {

        event.reduceSeats(100);

        assertEquals(0, event.getSeatsAvailable());

        Event updatedEvent = eventService.addSeats(
                1L,
                25
        );

        assertEquals(
                25,
                updatedEvent.getSeatsAvailable()
        );
    }

    // Test 3: Reject zero seats
    @Test
    void shouldRejectZeroSeats() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.addSeats(1L, 0)
        );

        assertEquals(100, event.getSeatsAvailable());

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    // Test 4: Reject negative seats
    @Test
    void shouldRejectNegativeSeats() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.addSeats(1L, -10)
        );

        assertEquals(100, event.getSeatsAvailable());

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    // Test 5: Reject null seats
    @Test
    void shouldRejectNullSeats() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.addSeats(1L, null)
        );

        assertEquals(100, event.getSeatsAvailable());

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    // Test 6: Reject nonexistent event
    @Test
    void shouldRejectNonExistingEvent() {

        when(eventRepository.findByIdForUpdate(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                EventNotFoundException.class,
                () -> eventService.addSeats(999L, 50)
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    // Test 7: Reject invalid event ID
    @Test
    void shouldRejectInvalidEventId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.addSeats(-1L, 50)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.addSeats(0L, 50)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.addSeats(null, 50)
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    // Test 8: Prevent integer overflow
    @Test
    void shouldRejectSeatCountOverflow() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.addSeats(
                        1L,
                        Integer.MAX_VALUE
                )
        );

        assertEquals(100, event.getSeatsAvailable());

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    // Test 9: Preserve other event details
    @Test
    void shouldPreserveOtherEventDetails() {

        LocalDateTime originalDate =
                event.getEventDateTime();

        Event updatedEvent = eventService.addSeats(
                1L,
                50
        );

        assertEquals(
                "EVT001",
                updatedEvent.getEventCode()
        );

        assertEquals(
                "Music Festival",
                updatedEvent.getName()
        );

        assertEquals(
                "Bengaluru",
                updatedEvent.getVenue()
        );

        assertEquals(
                "Music",
                updatedEvent.getCategory()
        );

        assertEquals(
                new BigDecimal("500.00"),
                updatedEvent.getTicketPrice()
        );

        assertEquals(
                originalDate,
                updatedEvent.getEventDateTime()
        );

        assertEquals(
                150,
                updatedEvent.getSeatsAvailable()
        );
    }

    // Test 10: Lock event before adding seats
    @Test
    void shouldLockEventBeforeAddingSeats() {

        eventService.addSeats(1L, 50);

        var inOrder = inOrder(eventRepository);

        inOrder.verify(eventRepository)
                .findByIdForUpdate(1L);

        inOrder.verify(eventRepository)
                .save(event);
    }
}