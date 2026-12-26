package com.engage.analytics.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record DashboardResponse(
        String dashboardId,
        String name,
        List<String> widgets,
        Map<String, Long> values,
        Instant updatedAt
) {
}
