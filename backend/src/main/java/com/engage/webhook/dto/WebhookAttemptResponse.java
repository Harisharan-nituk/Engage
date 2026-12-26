package com.engage.webhook.dto;

import java.time.Instant;

public record WebhookAttemptResponse(
        String webhookId,
        String eventName,
        String status,
        Integer httpStatus,
        String error,
        Instant createdAt
) {
}
