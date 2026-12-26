package com.engage.audit.dto;

import java.time.Instant;
import java.util.Map;

public record AuditLogResponse(
        String id,
        String actorUserId,
        String action,
        String resourceType,
        String resourceId,
        Map<String, Object> metadata,
        Instant createdAt
) {
}
