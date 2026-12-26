package com.engage.apikey.dto;

import java.time.Instant;

public record ApiKeyResponse(
        String keyId,
        String name,
        String prefix,
        boolean revoked,
        Instant lastUsedAt,
        Instant createdAt,
        String secret
) {
}
