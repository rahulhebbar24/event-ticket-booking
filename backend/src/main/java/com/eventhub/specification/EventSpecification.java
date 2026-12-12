
package com.eventhub.specification;

import com.eventhub.model.Event;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class EventSpecification {

    private EventSpecification() {
    }

    public static Specification<Event> filterEvents(
            String name,
            String venue,
            String category,
            LocalDateTime startDate,
            LocalDateTime endDate,
            BigDecimal minPrice,
            BigDecimal maxPrice
    ) {

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Search by event name
            if (name != null && !name.isBlank()) {

                predicates.add(
                        cb.like(
                                cb.lower(root.get("name")),
                                containsPattern(name),
                                '\\'
                        )
                );
            }

            // Filter by venue
            if (venue != null && !venue.isBlank()) {

                predicates.add(
                        cb.like(
                                cb.lower(root.get("venue")),
                                containsPattern(venue),
                                '\\'
                        )
                );
            }

            // Filter by category
            if (category != null && !category.isBlank()) {

                predicates.add(
                        cb.equal(
                                cb.lower(root.get("category")),
                                category.trim()
                                        .toLowerCase(Locale.ROOT)
                        )
                );
            }

            // Filter by start date
            if (startDate != null) {

                predicates.add(
                        cb.greaterThanOrEqualTo(
                                root.<LocalDateTime>get("eventDateTime"),
                                startDate
                        )
                );
            }

            // Filter by end date
            if (endDate != null) {

                predicates.add(
                        cb.lessThanOrEqualTo(
                                root.<LocalDateTime>get("eventDateTime"),
                                endDate
                        )
                );
            }

            // Filter by minimum price
            if (minPrice != null) {

                predicates.add(
                        cb.greaterThanOrEqualTo(
                                root.<BigDecimal>get("ticketPrice"),
                                minPrice
                        )
                );
            }

            // Filter by maximum price
            if (maxPrice != null) {

                predicates.add(
                        cb.lessThanOrEqualTo(
                                root.<BigDecimal>get("ticketPrice"),
                                maxPrice
                        )
                );
            }

            return cb.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }

    // Escape SQL LIKE wildcard characters
    private static String containsPattern(String value) {

        String escaped = value.trim()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");

        return "%" + escaped + "%";
    }
}
