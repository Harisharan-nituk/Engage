package com.engage.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateCatalogItemRequest(
        @NotBlank @Size(max = 80) String sku,
        @NotBlank @Size(max = 160) String name,
        @Size(max = 80) String category,
        BigDecimal price,
        Boolean available
) {
}
