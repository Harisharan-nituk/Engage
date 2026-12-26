package com.engage.organization.dto;

import com.engage.organization.enums.OrganizationStatus;

import java.time.Instant;

public record OrganizationResponse(
        String id,
        String name,
        String slug,
        OrganizationStatus status,
        boolean campaignApprovalRequired,
        int maxMessagesPerCustomerPerDay,
        boolean quietHoursEnabled,
        int quietHoursStartHour,
        int quietHoursEndHour,
        String timezone,
        java.util.List<String> allowedIps,
        Instant createdAt,
        Instant updatedAt
) {
}
