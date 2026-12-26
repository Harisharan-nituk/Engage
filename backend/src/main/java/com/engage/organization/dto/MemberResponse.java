package com.engage.organization.dto;

import com.engage.organization.enums.MembershipStatus;
import com.engage.organization.enums.Role;

import java.time.Instant;

public record MemberResponse(
        String membershipId,
        String userId,
        String email,
        String firstName,
        String lastName,
        Role role,
        MembershipStatus status,
        Instant createdAt
) {
}
