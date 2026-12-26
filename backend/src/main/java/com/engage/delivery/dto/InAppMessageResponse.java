package com.engage.delivery.dto;

import java.time.Instant;

public record InAppMessageResponse(
        String messageId,
        String customerId,
        String sourceId,
        String title,
        String body,
        boolean read,
        String displayType,
        Instant createdAt
) {
}
