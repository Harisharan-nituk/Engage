package com.engage.customer.controller;

import com.engage.common.api.ApiResponse;
import com.engage.customer.dto.CustomAttributeRequest;
import com.engage.customer.dto.CustomAttributeResponse;
import com.engage.customer.service.CustomAttributeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/custom-attributes")
@Tag(name = "Custom attributes")
public class CustomAttributeController {

    private final CustomAttributeService customAttributeService;

    public CustomAttributeController(CustomAttributeService customAttributeService) {
        this.customAttributeService = customAttributeService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('customers:read')")
    @Operation(summary = "List custom attribute definitions")
    public ApiResponse<List<CustomAttributeResponse>> list() {
        return ApiResponse.ok("Custom attributes loaded", customAttributeService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('customers:write')")
    @Operation(summary = "Create a custom attribute definition")
    public ApiResponse<CustomAttributeResponse> create(@Valid @RequestBody CustomAttributeRequest request) {
        return ApiResponse.ok("Custom attribute created", customAttributeService.create(request));
    }
}
