package com.engage.customer.dto;

import com.engage.customer.enums.IdentityType;
import com.engage.customer.enums.ProfileStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record Customer360Response(
        String customerId,
        String externalId,
        String email,
        String phone,
        String firstName,
        String lastName,
        String gender,
        LocalDate dateOfBirth,
        String country,
        String city,
        String language,
        Map<String, Object> customAttributes,
        Instant registrationDate,
        Instant lastActiveAt,
        ProfileStatus status,
        List<IdentityResponse> identities,
        List<EventSummaryResponse> recentEvents,
        long eventCount,
        List<String> segmentMemberships,
        List<String> campaignHistory,
        List<String> journeyHistory
) {
    public record IdentityResponse(IdentityType type, String value, Instant createdAt) {
    }

    public record EventSummaryResponse(
            String eventId,
            String eventName,
            Instant occurredAt,
            Map<String, Object> properties,
            String source
    ) {
    }
}
