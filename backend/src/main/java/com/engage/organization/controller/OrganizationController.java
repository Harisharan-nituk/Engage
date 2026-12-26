package com.engage.organization.controller;

import com.engage.auth.dto.AuthResponse;
import com.engage.auth.service.AuthService;
import com.engage.common.api.ApiResponse;
import com.engage.organization.dto.CreateWorkspaceRequest;
import com.engage.organization.dto.OrganizationResponse;
import com.engage.organization.dto.UpdateOrganizationRequest;
import com.engage.organization.dto.WorkspaceResponse;
import com.engage.organization.service.OrganizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Organization")
public class OrganizationController {

    private final OrganizationService organizationService;
    private final AuthService authService;

    public OrganizationController(OrganizationService organizationService, AuthService authService) {
        this.organizationService = organizationService;
        this.authService = authService;
    }

    @GetMapping("/organizations/current")
    @PreAuthorize("hasAuthority('organization:read')")
    @Operation(summary = "Get the current organization")
    public ApiResponse<OrganizationResponse> current() {
        return ApiResponse.ok("Organization loaded", organizationService.current());
    }

    @PatchMapping("/organizations/current")
    @PreAuthorize("hasAuthority('organization:manage')")
    @Operation(summary = "Update the current organization")
    public ApiResponse<OrganizationResponse> update(@Valid @RequestBody UpdateOrganizationRequest request) {
        return ApiResponse.ok("Organization updated", organizationService.update(request));
    }

    @GetMapping("/workspaces")
    @PreAuthorize("hasAuthority('workspace:read')")
    @Operation(summary = "List workspaces in the current organization")
    public ApiResponse<List<WorkspaceResponse>> workspaces() {
        return ApiResponse.ok("Workspaces loaded", organizationService.listWorkspaces());
    }

    @PostMapping("/workspaces")
    @PreAuthorize("hasAuthority('workspace:manage')")
    @Operation(summary = "Create a workspace")
    public ApiResponse<WorkspaceResponse> createWorkspace(@Valid @RequestBody CreateWorkspaceRequest request) {
        return ApiResponse.ok("Workspace created", organizationService.createWorkspace(request));
    }

    @PostMapping("/workspaces/{id}/switch")
    @PreAuthorize("hasAuthority('workspace:read')")
    @Operation(summary = "Switch the active workspace and issue a new session")
    public ApiResponse<AuthResponse> switchWorkspace(@PathVariable String id) {
        return ApiResponse.ok("Workspace switched", authService.switchWorkspace(id));
    }
}
