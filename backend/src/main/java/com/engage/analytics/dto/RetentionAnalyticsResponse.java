package com.engage.analytics.dto;

public record RetentionAnalyticsResponse(
        int days,
        long eligibleCustomers,
        long retainedCustomers
) {
}
