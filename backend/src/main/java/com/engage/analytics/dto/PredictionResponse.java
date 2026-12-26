package com.engage.analytics.dto;

public record PredictionResponse(
        String customerId,
        int churnScore,
        int conversionScore,
        int dormancyScore,
        Integer bestHourUtc,
        String preferredChannel,
        String reason
) {
}
