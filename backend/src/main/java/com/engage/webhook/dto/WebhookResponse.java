package com.engage.webhook.dto;

import java.time.Instant;
import java.util.List;

public record WebhookResponse(
        String webhookId,
        String url,
        boolean enabled,
        List<String> events,
        boolean secretPresent,
        String secret,
        Instant createdAt
) {
    public WebhookResponse withSecret(String value) {
        return new WebhookResponse(webhookId, url, enabled, events, true, value, createdAt);
    }
}
