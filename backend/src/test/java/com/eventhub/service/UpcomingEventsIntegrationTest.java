package com.eventhub.service;

import com.eventhub.model.Event;
import com.eventhub.repository.EventRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UpcomingEventsIntegrationTest {

    @Autowired
    private EventService eventService;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EntityManager entityManager;

    private Event saveEvent(
            String name,
            LocalDateTime eventDateTime,
            Integer seatsAvailable
    ) {

        Event event = new Event(
                "EVT-" + UUID.randomUUID(),
                name,
                "Bengaluru",
                "Music",
                eventDateTime,
                new BigDecimal("500.00"),
                seatsAvailable
        );

        return eventRepository.saveAndFlush(event);
    }

    @Test
    void shouldReturnUpcomingEvents() {

        Event upcomingEvent = saveEvent(
                "Upcoming Music Festival",
                LocalDateTime.now().plusDays(10),
                100
        );

        List<Event> events =
                eventService.getAllEvents();

        assertTrue(
                events.stream().anyMatch(event ->
                        event.getId().equals(
                                upcomingEvent.getId()
                        )
                )
        );
    }

    @Test
    void shouldExcludePastEvents() {

        Event pastEvent = saveEvent(
                "Past Music Festival",
                LocalDateTime.now().minusDays(10),
                100
        );

        List<Event> events =
                eventService.getAllEvents();

        assertFalse(
                events.stream().anyMatch(event ->
                        event.getId().equals(
                                pastEvent.getId()
                        )
                )
        );
    }

    @Test
    void shouldReturnUpcomingEventsAndExcludePastEvents() {

        Event upcomingEvent = saveEvent(
                "Upcoming Conference",
                LocalDateTime.now().plusDays(5),
                100
        );

        Event pastEvent = saveEvent(
                "Past Conference",
                LocalDateTime.now().minusDays(5),
                100
        );

        List<Event> events =
                eventService.getAllEvents();

        assertTrue(
                events.stream().anyMatch(event ->
                        event.getId().equals(
                                upcomingEvent.getId()
                        )
                )
        );

        assertFalse(
                events.stream().anyMatch(event ->
                        event.getId().equals(
                                pastEvent.getId()
                        )
                )
        );
    }

    @Test
    void shouldIncludeUpcomingSoldOutEvents() {

        Event soldOutEvent = saveEvent(
                "Sold Out Concert",
                LocalDateTime.now().plusDays(7),
                0
        );

        List<Event> events =
                eventService.getAllEvents();

        assertTrue(
                events.stream().anyMatch(event ->
                        event.getId().equals(
                                soldOutEvent.getId()
                        )
                )
        );
    }

    @Test
    void shouldExcludeEventsThatHaveAlreadyStarted() {

        Event startedEvent = saveEvent(
                "Started Music Concert",
                LocalDateTime.now().minusMinutes(30),
                50
        );

        List<Event> events =
                eventService.getAllEvents();

        assertFalse(
                events.stream().anyMatch(event ->
                        event.getId().equals(
                                startedEvent.getId()
                        )
                )
        );
    }

    @Test
    void shouldReturnOnlyEventsWithFutureDates() {

        LocalDateTime now = LocalDateTime.now();

        saveEvent(
                "Future Event",
                now.plusDays(3),
                100
        );

        saveEvent(
                "Expired Event",
                now.minusDays(3),
                100
        );

        List<Event> events =
                eventService.getAllEvents();

        assertFalse(events.isEmpty());

        assertTrue(
                events.stream().allMatch(event ->
                        event.getEventDateTime().isAfter(now)
                )
        );
    }

    // Verify empty results when only past events exist

    @Test
    void shouldReturnEmptyListWhenNoUpcomingEventsExist() {

        LocalDateTime pastDate =
                LocalDateTime.now().minusDays(10);

        entityManager.flush();

        entityManager.createQuery(
                "UPDATE Event e SET e.eventDateTime = :pastDate"
        )
                .setParameter("pastDate", pastDate)
                .executeUpdate();

        entityManager.clear();

        Event pastEvent = saveEvent(
                "Expired Music Festival",
                pastDate,
                100
        );

        assertTrue(
                eventRepository.existsById(
                        pastEvent.getId()
                )
        );

        List<Event> events =
                eventService.getAllEvents();

        assertNotNull(events);
        assertTrue(events.isEmpty());
    }
}