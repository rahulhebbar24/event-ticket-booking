package com.eventhub.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 22, scale = 2)
    private BigDecimal totalPrice;

    @Column(nullable = false)
    private LocalDateTime bookingDateTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    protected Booking() {
    }

    public Booking(
            User user,
            Event event,
            Integer quantity
    ) {

        if (user == null || event == null) {
            throw new IllegalArgumentException(
                    "User and event are required"
            );
        }

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Ticket quantity must be positive"
            );
        }

        this.user = user;
        this.event = event;
        this.quantity = quantity;

        this.totalPrice = event.getTicketPrice()
                .multiply(BigDecimal.valueOf(quantity));

        this.bookingDateTime = LocalDateTime.now();

        this.status = BookingStatus.CONFIRMED;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Event getEvent() {
        return event;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public LocalDateTime getBookingDateTime() {
        return bookingDateTime;
    }

    public BookingStatus getStatus() {
        return status;
    }

    // Cancel a confirmed booking
    public void cancel() {

        if (status == BookingStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Booking is already cancelled"
            );
        }

        this.status = BookingStatus.CANCELLED;
    }
}