package com.engage.organization.dto;

import com.engage.organization.enums.InvitationStatus;
import com.engage.organization.enums.Role;

import java.time.Instant;

public record InvitationResponse(
        String id,
        String email,
        Role role,
        InvitationStatus status,
        Instant expiresAt,
        String invitationToken,
        boolean emailDeliveryConfigured
) {
}
