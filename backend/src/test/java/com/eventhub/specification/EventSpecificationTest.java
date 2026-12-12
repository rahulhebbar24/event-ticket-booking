
package com.eventhub.specification;

import com.eventhub.model.Event;
import com.eventhub.repository.EventRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EventSpecificationTest {

    @Autowired
    private EventRepository eventRepository;

    private LocalDateTime eventDate;

    @BeforeEach
    void setUp() {

        eventDate = LocalDateTime.now().plusDays(10);

        eventRepository.save(new Event(
                "SPEC-001",
                "Music Concert",
                "Bengaluru",
                "Music",
                eventDate,
                new BigDecimal("500"),
                100
        ));

        eventRepository.save(new Event(
                "SPEC-002",
                "Cricket Match",
                "Mumbai",
                "Sports",
                eventDate.plusDays(5),
                new BigDecimal("1000"),
                200
        ));

        eventRepository.save(new Event(
                "SPEC-003",
                "Tech Conference",
                "Bengaluru",
                "Technology",
                eventDate.plusDays(10),
                new BigDecimal("1500"),
                50
        ));
    }

    @Test
    void shouldSearchByEventName() {

        List<Event> events = eventRepository.findAll(
                EventSpecification.filterEvents(
                        "Music Concert", null, null,
                        null, null, null, null
                )
        );

        assertTrue(events.stream().anyMatch(
                event -> event.getEventCode().equals("SPEC-001")
        ));

        assertTrue(events.stream().allMatch(
                event -> event.getName().toLowerCase()
                        .contains("music concert")
        ));
    }

    @Test
    void shouldSearchIgnoringCase() {

        List<Event> events = eventRepository.findAll(
                EventSpecification.filterEvents(
                        "CRICKET MATCH", null, null,
                        null, null, null, null
                )
        );

        assertTrue(events.stream().anyMatch(
                event -> event.getEventCode().equals("SPEC-002")
        ));
    }

    @Test
    void shouldFilterByVenue() {

        List<Event> events = eventRepository.findAll(
                EventSpecification.filterEvents(
                        null, "Bengaluru", null,
                        null, null, null, null
                )
        );

        assertTrue(events.stream().anyMatch(
                event -> event.getEventCode().equals("SPEC-001")
        ));

        assertTrue(events.stream().anyMatch(
                event -> event.getEventCode().equals("SPEC-003")
        ));

        assertTrue(events.stream().allMatch(
                event -> event.getVenue().toLowerCase()
                        .contains("bengaluru")
        ));
    }

    @Test
    void shouldFilterByCategory() {

        List<Event> events = eventRepository.findAll(
                EventSpecification.filterEvents(
                        null, null, "Sports",
                        null, null, null, null
                )
        );

        assertTrue(events.stream().anyMatch(
                event -> event.getEventCode().equals("SPEC-002")
        ));

        assertTrue(events.stream().allMatch(
                event -> event.getCategory()
                        .equalsIgnoreCase("Sports")
        ));
    }

    @Test
    void shouldFilterByPriceRange() {

        List<Event> events = eventRepository.findAll(
                EventSpecification.filterEvents(
                        null, null, null,
                        null, null,
                        new BigDecimal("400"),
                        new BigDecimal("600")
                )
        );

        assertTrue(events.stream().anyMatch(
                event -> event.getEventCode().equals("SPEC-001")
        ));

        assertTrue(events.stream().allMatch(event ->
                event.getTicketPrice().compareTo(
                        new BigDecimal("400")) >= 0
                && event.getTicketPrice().compareTo(
                        new BigDecimal("600")) <= 0
        ));
    }

    @Test
    void shouldFilterByDateRange() {

        LocalDateTime start = eventDate.minusDays(1);
        LocalDateTime end = eventDate.plusDays(1);

        List<Event> events = eventRepository.findAll(
                EventSpecification.filterEvents(
                        null, null, null,
                        start, end, null, null
                )
        );

        assertTrue(events.stream().anyMatch(
                event -> event.getEventCode().equals("SPEC-001")
        ));

        assertTrue(events.stream().allMatch(event ->
                !event.getEventDateTime().isBefore(start)
                && !event.getEventDateTime().isAfter(end)
        ));
    }

    @Test
    void shouldSupportCombinedFilters() {

        List<Event> events = eventRepository.findAll(
                EventSpecification.filterEvents(
                        "Music",
                        "Bengaluru",
                        "Music",
                        null,
                        null,
                        new BigDecimal("400"),
                        new BigDecimal("600")
                )
        );

        assertTrue(events.stream().anyMatch(
                event -> event.getEventCode().equals("SPEC-001")
        ));

        assertTrue(events.stream().allMatch(event ->
                event.getName().toLowerCase().contains("music")
                && event.getVenue().toLowerCase().contains("bengaluru")
                && event.getCategory().equalsIgnoreCase("Music")
                && event.getTicketPrice().compareTo(
                        new BigDecimal("400")) >= 0
                && event.getTicketPrice().compareTo(
                        new BigDecimal("600")) <= 0
        ));
    }

    @Test
    void shouldReturnEmptyListWhenNoEventsMatch() {

        List<Event> events = eventRepository.findAll(
                EventSpecification.filterEvents(
                        "NonExistingEventXYZ987",
                        null, null,
                        null, null, null, null
                )
        );

        assertTrue(events.isEmpty());
    }
}
