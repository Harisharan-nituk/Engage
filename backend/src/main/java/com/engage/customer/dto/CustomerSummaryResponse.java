package com.engage.customer.dto;

import com.engage.customer.enums.ProfileStatus;

import java.time.Instant;

public record CustomerSummaryResponse(
        String customerId,
        String externalId,
        String email,
        String phone,
        String firstName,
        String lastName,
        String country,
        String city,
        ProfileStatus status,
        Instant lastActiveAt,
        Instant createdAt
) {
}
