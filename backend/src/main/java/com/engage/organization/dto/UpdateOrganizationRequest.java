package com.engage.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateOrganizationRequest(
        @NotBlank @Size(max = 120) String name,
        Boolean campaignApprovalRequired,
        Integer maxMessagesPerCustomerPerDay,
        Boolean quietHoursEnabled,
        Integer quietHoursStartHour,
        Integer quietHoursEndHour,
        String timezone,
        java.util.List<String> allowedIps
) {
}
