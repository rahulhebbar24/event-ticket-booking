package com.eventhub.service;

import com.eventhub.model.Event;
import com.eventhub.repository.EventRepository;
import com.eventhub.repository.BookingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class EventServiceTest {

    private EventRepository eventRepository;
    private EventService eventService;
    private LocalDateTime eventDateTime;

    @BeforeEach
    void setUp() {

        eventRepository = mock(EventRepository.class);
        eventService = new EventService(eventRepository, mock(BookingRepository.class));
        eventDateTime = LocalDateTime.now().plusDays(10);

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Event createEvent() {

        return eventService.createEvent(
                "EVT001",
                "Music Concert",
                "Bengaluru",
                "Music",
                eventDateTime,
                new BigDecimal("500.00"),
                100
        );
    }

    @Test
    void shouldCreateEventWithValidDetails() {

        Event event = createEvent();

        assertNotNull(event);
        assertEquals("EVT001", event.getEventCode());
        assertEquals("Music Concert", event.getName());
        assertEquals("Bengaluru", event.getVenue());
        assertEquals("Music", event.getCategory());
        assertEquals(eventDateTime, event.getEventDateTime());
        assertEquals(
                new BigDecimal("500.00"),
                event.getTicketPrice()
        );
        assertEquals(100, event.getSeatsAvailable());
    }

    @Test
    void shouldSaveEventInRepository() {

        createEvent();

        ArgumentCaptor<Event> captor =
                ArgumentCaptor.forClass(Event.class);

        verify(eventRepository).save(captor.capture());

        assertEquals(
                "EVT001",
                captor.getValue().getEventCode()
        );
    }

    @Test
    void shouldRejectDuplicateEventCode() {

        when(eventRepository.existsByEventCode("EVT001"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                this::createEvent
        );

        verify(eventRepository, never())
                .save(any(Event.class));
    }

    @Test
    void shouldRejectBlankEventCode() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(
                        "",
                        "Music Concert",
                        "Bengaluru",
                        "Music",
                        eventDateTime,
                        new BigDecimal("500.00"),
                        100
                )
        );
    }

    @Test
    void shouldRejectBlankEventName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(
                        "EVT001",
                        "",
                        "Bengaluru",
                        "Music",
                        eventDateTime,
                        new BigDecimal("500.00"),
                        100
                )
        );
    }

    @Test
    void shouldRejectBlankVenue() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(
                        "EVT001",
                        "Music Concert",
                        "",
                        "Music",
                        eventDateTime,
                        new BigDecimal("500.00"),
                        100
                )
        );
    }

    @Test
    void shouldRejectBlankCategory() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(
                        "EVT001",
                        "Music Concert",
                        "Bengaluru",
                        "",
                        eventDateTime,
                        new BigDecimal("500.00"),
                        100
                )
        );
    }

    @Test
    void shouldRejectPastEventDate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(
                        "EVT001",
                        "Music Concert",
                        "Bengaluru",
                        "Music",
                        LocalDateTime.now().minusDays(1),
                        new BigDecimal("500.00"),
                        100
                )
        );
    }

    @Test
    void shouldRejectNegativeTicketPrice() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(
                        "EVT001",
                        "Music Concert",
                        "Bengaluru",
                        "Music",
                        eventDateTime,
                        new BigDecimal("-500.00"),
                        100
                )
        );
    }

    @Test
    void shouldRejectNegativeSeats() {

        assertThrows(
                IllegalArgumentException.class,
                () -> eventService.createEvent(
                        "EVT001",
                        "Music Concert",
                        "Bengaluru",
                        "Music",
                        eventDateTime,
                        new BigDecimal("500.00"),
                        -10
                )
        );
    }
}