package com.engage.analytics.dto;

public record CohortRowResponse(
        String cohort,
        long customers,
        long customersWithEvents,
        long storedEvents
) {
}
