package com.engage.auth.dto;

import com.engage.organization.enums.Role;

import java.util.List;
import java.util.Set;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        UserSummary user,
        OrganizationSummary organization,
        WorkspaceSummary workspace,
        Role role,
        Set<String> permissions,
        List<MembershipSummary> memberships
) {
    public record UserSummary(String id, String email, String firstName, String lastName) {
    }

    public record OrganizationSummary(String id, String name, String slug) {
    }

    public record WorkspaceSummary(String id, String name, String environment) {
    }

    public record MembershipSummary(String organizationId, String organizationName, Role role) {
    }
}
