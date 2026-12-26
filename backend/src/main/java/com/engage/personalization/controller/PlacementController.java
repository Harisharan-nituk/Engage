package com.engage.personalization.controller;

import com.engage.common.api.ApiResponse;
import com.engage.personalization.dto.PlacementResponse;
import com.engage.personalization.service.PlacementService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/personalization/placements")
public class PlacementController {

    private final PlacementService placementService;

    public PlacementController(PlacementService placementService) {
        this.placementService = placementService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('personalization:read')")
    public ApiResponse<List<PlacementResponse>> list() {
        return ApiResponse.ok("Placements loaded", placementService.list());
    }

    @GetMapping("/{placementId}/preview")
    @PreAuthorize("hasAuthority('personalization:read')")
    public ApiResponse<PlacementResponse> preview(@PathVariable String placementId, @RequestParam String customerId) {
        return ApiResponse.ok("Placement preview rendered from the stored customer profile", placementService.preview(placementId, customerId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('templates:write') or hasAuthority('campaigns:write')")
    public ApiResponse<PlacementResponse> create(@RequestBody Map<String, String> request) {
        return ApiResponse.ok("Placement saved", placementService.create(
                request.get("name"),
                request.get("page"),
                request.get("segmentId"),
                request.get("body")
        ));
    }
}
