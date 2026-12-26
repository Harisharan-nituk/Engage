package com.engage.event.dto;

import java.time.Instant;
import java.util.Map;

public record EventResponse(
        String eventId,
        String customerId,
        String anonymousId,
        String eventName,
        Instant occurredAt,
        Map<String, Object> properties,
        String source,
        String platform,
        String sessionId,
        String conflictId,
        Instant createdAt
) {
}
