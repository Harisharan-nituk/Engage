package com.engage.audience.controller;

import com.engage.audience.service.AudienceSyncService;
import com.engage.common.api.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/audience-destinations")
public class AudienceDestinationController {

    private final AudienceSyncService audienceSyncService;

    public AudienceDestinationController(AudienceSyncService audienceSyncService) {
        this.audienceSyncService = audienceSyncService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('segments:read')")
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok("Audience destinations loaded", audienceSyncService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('segments:write')")
    public ApiResponse<Map<String, Object>> save(@RequestBody Map<String, String> request) {
        return ApiResponse.ok("Audience destination stored", audienceSyncService.save(request));
    }

    @PostMapping("/{destinationId}/sync")
    @PreAuthorize("hasAuthority('segments:write')")
    public ApiResponse<Map<String, Object>> sync(@PathVariable String destinationId, @RequestBody Map<String, String> request) {
        return ApiResponse.ok(
                "Audience sync recorded. The destination is marked synced only when the provider accepts the hashed audience.",
                audienceSyncService.sync(destinationId, request.get("segmentId"))
        );
    }
}
