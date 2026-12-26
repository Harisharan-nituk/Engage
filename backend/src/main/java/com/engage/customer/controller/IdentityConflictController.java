package com.engage.customer.controller;

import com.engage.common.api.ApiResponse;
import com.engage.customer.dto.IdentityConflictResponse;
import com.engage.customer.dto.ResolveConflictRequest;
import com.engage.customer.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/identity-conflicts")
@Tag(name = "Identity conflicts")
public class IdentityConflictController {

    private final CustomerService customerService;

    public IdentityConflictController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('customers:read')")
    @Operation(summary = "List open identity conflicts")
    public ApiResponse<List<IdentityConflictResponse>> list() {
        return ApiResponse.ok("Identity conflicts loaded", customerService.listOpenConflicts());
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasAuthority('customers:write')")
    @Operation(summary = "Resolve an identity conflict by merging or keeping profiles separate")
    public ApiResponse<IdentityConflictResponse> resolve(
            @PathVariable String id,
            @Valid @RequestBody ResolveConflictRequest request
    ) {
        return ApiResponse.ok("Identity conflict resolved", customerService.resolveConflict(id, request));
    }
}
