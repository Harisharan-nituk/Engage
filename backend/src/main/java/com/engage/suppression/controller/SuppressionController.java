package com.engage.suppression.controller;

import com.engage.common.api.ApiResponse;
import com.engage.suppression.dto.SaveSuppressionRequest;
import com.engage.suppression.dto.SuppressionResponse;
import com.engage.suppression.service.SuppressionService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/suppressions")
public class SuppressionController {

    private final SuppressionService suppressionService;

    public SuppressionController(SuppressionService suppressionService) {
        this.suppressionService = suppressionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('consent:read') or hasAuthority('consent:manage')")
    public ApiResponse<List<SuppressionResponse>> list() {
        return ApiResponse.ok("Suppressions loaded", suppressionService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('consent:manage')")
    public ApiResponse<SuppressionResponse> save(@Valid @RequestBody SaveSuppressionRequest request) {
        return ApiResponse.ok("Suppression saved", suppressionService.save(request));
    }
}
