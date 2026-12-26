package com.engage.analytics.dto;

import java.util.List;

public record CustomerAnalyticsResponse(
        long activeProfiles,
        long storedEvents,
        long customersWithEvents,
        List<NamedCountResponse> eventCounts
) {
}
