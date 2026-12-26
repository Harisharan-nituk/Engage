package com.engage.catalog.dto;

public record RankedRecommendationResponse(
        String itemId,
        String sku,
        String name,
        String category,
        java.math.BigDecimal price,
        boolean available,
        double score,
        String strategy,
        String reason
) {
}
