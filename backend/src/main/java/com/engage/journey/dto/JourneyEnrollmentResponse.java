package com.engage.journey.dto;

import com.engage.journey.enums.EnrollmentStatus;

import java.time.Instant;

public record JourneyEnrollmentResponse(
        String enrollmentId,
        String journeyId,
        String customerId,
        EnrollmentStatus status,
        int currentStepIndex,
        Instant stepStartedAt,
        Instant enrolledAt,
        Instant completedAt,
        boolean deliveryAttempted
) {
}
