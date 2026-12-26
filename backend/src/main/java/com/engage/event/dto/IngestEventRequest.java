package com.engage.event.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;

public record IngestEventRequest(
        @Size(max = 120) String eventId,
        @NotBlank @Size(max = 80) String eventName,
        Instant occurredAt,
        @Size(max = 120) String customerId,
        @Size(max = 120) String externalId,
        @Size(max = 120) String anonymousId,
        @Email @Size(max = 160) String email,
        @Size(max = 32) String phone,
        Map<String, Object> properties,
        @Size(max = 80) String source,
        @Size(max = 40) String platform,
        @Size(max = 120) String sessionId
) {
}
