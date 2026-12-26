package com.engage.analytics.dto;

import java.util.List;

public record FunnelAnalyticsResponse(List<FunnelStepResponse> steps) {
}
