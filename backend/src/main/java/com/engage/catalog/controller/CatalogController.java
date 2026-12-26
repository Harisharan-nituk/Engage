package com.engage.catalog.controller;

import com.engage.catalog.dto.CatalogItemResponse;
import com.engage.catalog.dto.CreateCatalogItemRequest;
import com.engage.catalog.dto.RankedRecommendationResponse;
import com.engage.catalog.service.CatalogService;
import com.engage.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
@Tag(name = "Catalog")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('catalog:read')")
    public ApiResponse<List<CatalogItemResponse>> list() {
        return ApiResponse.ok("Catalog loaded", catalogService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('catalog:write')")
    public ApiResponse<CatalogItemResponse> create(@Valid @RequestBody CreateCatalogItemRequest request) {
        return ApiResponse.ok("Catalog item created", catalogService.create(request));
    }

    @GetMapping("/recommendations")
    @PreAuthorize("hasAuthority('catalog:read')")
    public ApiResponse<List<CatalogItemResponse>> recommendations(@RequestParam String customerId) {
        return ApiResponse.ok("Recommendations loaded from stored catalog items and events", catalogService.recommendations(customerId));
    }

    @GetMapping("/recommendations/ranked")
    @PreAuthorize("hasAuthority('catalog:read')")
    public ApiResponse<List<RankedRecommendationResponse>> ranked(@RequestParam String customerId) {
        return ApiResponse.ok(
                "Ranked recommendations loaded from stored catalog interactions",
                catalogService.rankedRecommendations(customerId)
        );
    }

    @GetMapping("/similar")
    @PreAuthorize("hasAuthority('catalog:read')")
    public ApiResponse<List<CatalogItemResponse>> similar(@RequestParam String sku) {
        return ApiResponse.ok("Similar items loaded from stored catalog categories", catalogService.similar(sku));
    }

    @GetMapping("/frequently-bought-together")
    @PreAuthorize("hasAuthority('catalog:read')")
    public ApiResponse<List<RankedRecommendationResponse>> frequentlyBoughtTogether(@RequestParam String sku) {
        return ApiResponse.ok(
                "Frequently bought together items loaded from stored catalog interactions",
                catalogService.frequentlyBoughtTogether(sku)
        );
    }
}
