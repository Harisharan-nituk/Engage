package com.engage.consent.controller;

import com.engage.common.api.ApiResponse;
import com.engage.consent.dto.ConsentResponse;
import com.engage.consent.dto.SaveConsentRequest;
import com.engage.consent.service.ConsentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/consents")
@Tag(name = "Consent")
public class ConsentController {

    private final ConsentService consentService;

    public ConsentController(ConsentService consentService) {
        this.consentService = consentService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('consent:read')")
    public ApiResponse<List<ConsentResponse>> list() {
        return ApiResponse.ok("Consent records loaded", consentService.list());
    }

    @GetMapping("/customers/{customerId}")
    @PreAuthorize("hasAuthority('consent:read')")
    public ApiResponse<List<ConsentResponse>> forCustomer(@PathVariable String customerId) {
        return ApiResponse.ok("Customer consent loaded", consentService.forCustomer(customerId));
    }

    @PutMapping
    @PreAuthorize("hasAuthority('consent:manage')")
    public ApiResponse<ConsentResponse> save(@Valid @RequestBody SaveConsentRequest request) {
        return ApiResponse.ok("Consent saved", consentService.save(request));
    }
}
