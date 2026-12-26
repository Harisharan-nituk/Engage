package com.engage.analytics.dto;

import java.util.List;

public record SourceAnalyticsResponse(
        long storedEvents,
        long sessions,
        List<NamedCountResponse> sources,
        List<NamedCountResponse> platforms,
        long uninstallEvents
) {
}
