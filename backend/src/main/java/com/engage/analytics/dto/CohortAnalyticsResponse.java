package com.engage.analytics.dto;

import java.util.List;

public record CohortAnalyticsResponse(List<CohortRowResponse> cohorts) {
}
