package com.engage.analytics.dto;

import java.util.List;

public record PathAnalyticsResponse(
        String direction,
        String eventName,
        int steps,
        int windowHours,
        boolean collapseRepeats,
        long startingCustomers,
        List<PathNodeResponse> nodes,
        List<PathLinkResponse> links
) {
}
