package com.engage.customer.dto;

import java.time.Instant;

public record CustomAttributeResponse(String key, String label, String dataType, Instant createdAt) {
}
