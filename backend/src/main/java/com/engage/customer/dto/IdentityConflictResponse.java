package com.engage.customer.dto;

import com.engage.customer.enums.ConflictStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record IdentityConflictResponse(
        String id,
        List<String> customerIds,
        Map<String, String> incomingIdentities,
        ConflictStatus status,
        Instant createdAt
) {
}
