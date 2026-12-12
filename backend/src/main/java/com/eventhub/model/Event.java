package com.eventhub.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventCode;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String venue;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private LocalDateTime eventDateTime;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal ticketPrice;

    @Column(nullable = false)
    private Integer seatsAvailable;

    protected Event() {
    }

    public Event(
            String eventCode,
            String name,
            String venue,
            String category,
            LocalDateTime eventDateTime,
            BigDecimal ticketPrice,
            Integer seatsAvailable
    ) {
        this.eventCode = eventCode;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.eventDateTime = eventDateTime;
        this.ticketPrice = ticketPrice;
        this.seatsAvailable = seatsAvailable;
    }

    public Long getId() {
        return id;
    }

    public String getEventCode() {
        return eventCode;
    }

    public String getName() {
        return name;
    }

    public String getVenue() {
        return venue;
    }

    public String getCategory() {
        return category;
    }

    public LocalDateTime getEventDateTime() {
        return eventDateTime;
    }

    public BigDecimal getTicketPrice() {
        return ticketPrice;
    }

    public Integer getSeatsAvailable() {
        return seatsAvailable;
    }

    // Update existing event details
    public void updateDetails(
            String eventCode,
            String name,
            String venue,
            String category,
            LocalDateTime eventDateTime,
            BigDecimal ticketPrice,
            Integer seatsAvailable
    ) {
        this.eventCode = eventCode;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.eventDateTime = eventDateTime;
        this.ticketPrice = ticketPrice;
        this.seatsAvailable = seatsAvailable;
    }

    // Reduce seats after successful booking
    public void reduceSeats(Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Ticket quantity must be positive"
            );
        }

        if (quantity > seatsAvailable) {
            throw new IllegalArgumentException(
                    "Insufficient available seats"
            );
        }

        this.seatsAvailable -= quantity;
    }

    // Restore seats after booking cancellation
    public void restoreSeats(Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Ticket quantity must be positive"
            );
        }

        this.seatsAvailable = Math.addExact(
                this.seatsAvailable,
                quantity
        );
    }
}