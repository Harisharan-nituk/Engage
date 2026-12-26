package com.engage.personalization.dto;

import java.time.Instant;

public record PlacementResponse(
        String placementId,
        String name,
        String page,
        String segmentId,
        String body,
        boolean enabled,
        Instant createdAt
) {
}
