package com.engage.privacy.controller;

import com.engage.common.api.ApiResponse;
import com.engage.privacy.dto.CustomerExportResponse;
import com.engage.privacy.service.PrivacyService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/privacy")
public class PrivacyController {

    private final PrivacyService privacyService;

    public PrivacyController(PrivacyService privacyService) {
        this.privacyService = privacyService;
    }

    @GetMapping("/customers/{customerId}/export")
    @PreAuthorize("hasAuthority('customers:read')")
    public ApiResponse<CustomerExportResponse> export(@PathVariable String customerId) {
        return ApiResponse.ok("Customer data exported from stored records", privacyService.export(customerId));
    }

    @PostMapping("/customers/{customerId}/erase")
    @PreAuthorize("hasAuthority('customers:write')")
    public ApiResponse<Void> erase(@PathVariable String customerId) {
        privacyService.erase(customerId);
        return ApiResponse.ok("Customer profile erased. Analytics counts use remaining stored records.", null);
    }
}
