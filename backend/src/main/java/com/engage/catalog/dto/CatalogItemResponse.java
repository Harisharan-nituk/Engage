package com.engage.catalog.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CatalogItemResponse(
        String itemId,
        String sku,
        String name,
        String category,
        BigDecimal price,
        boolean available,
        Instant createdAt
) {
}
