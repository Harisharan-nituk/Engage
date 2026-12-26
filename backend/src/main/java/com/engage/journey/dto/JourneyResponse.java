package com.engage.journey.dto;

import com.engage.journey.enums.JourneyStatus;

import java.time.Instant;
import java.util.List;

public record JourneyResponse(
        String journeyId,
        String name,
        String segmentId,
        String segmentName,
        JourneyStatus status,
        List<JourneyStepResponse> steps,
        boolean executionAttempted,
        boolean executionReady,
        Instant publishedAt,
        Instant createdAt
) {
}
