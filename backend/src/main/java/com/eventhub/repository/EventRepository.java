package com.eventhub.repository;

import com.eventhub.model.Event;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository
        extends JpaRepository<Event, Long>,
                JpaSpecificationExecutor<Event> {

    boolean existsByEventCode(String eventCode);

    // Retrieve only upcoming events
    List<Event> findByEventDateTimeAfter(
            LocalDateTime dateTime
    );

    // Lock event during concurrent seat updates
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdForUpdate(
            @Param("id") Long id
    );
}