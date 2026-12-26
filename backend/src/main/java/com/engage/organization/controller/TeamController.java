package com.engage.organization.controller;

import com.engage.common.api.ApiResponse;
import com.engage.organization.dto.InvitationResponse;
import com.engage.organization.dto.InviteMemberRequest;
import com.engage.organization.dto.MemberResponse;
import com.engage.organization.dto.RoleResponse;
import com.engage.organization.dto.UpdateMemberRoleRequest;
import com.engage.organization.dto.UpdateRolePermissionsRequest;
import com.engage.organization.enums.Role;
import com.engage.organization.service.RoleService;
import com.engage.organization.service.TeamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@Tag(name = "Team")
public class TeamController {

    private final TeamService teamService;
    private final RoleService roleService;

    public TeamController(TeamService teamService, RoleService roleService) {
        this.teamService = teamService;
        this.roleService = roleService;
    }

    @GetMapping("/team/members")
    @PreAuthorize("hasAuthority('team:read')")
    @Operation(summary = "List organization members")
    public ApiResponse<List<MemberResponse>> members() {
        return ApiResponse.ok("Members loaded", teamService.listMembers());
    }

    @GetMapping("/team/invitations")
    @PreAuthorize("hasAuthority('team:manage')")
    @Operation(summary = "List pending invitations")
    public ApiResponse<List<InvitationResponse>> invitations() {
        return ApiResponse.ok("Invitations loaded", teamService.listPendingInvitations());
    }

    @PostMapping("/team/invitations")
    @PreAuthorize("hasAuthority('team:manage')")
    @Operation(summary = "Invite a team member")
    public ApiResponse<InvitationResponse> invite(@Valid @RequestBody InviteMemberRequest request) {
        InvitationResponse invitation = teamService.invite(request);
        String message = invitation.emailDeliveryConfigured()
                ? "Invitation created and emailed to the recipient."
                : "Invitation created. Email delivery is not ready; share the invitation token with the recipient.";
        return ApiResponse.ok(message, invitation);
    }

    @PatchMapping("/team/members/{id}")
    @PreAuthorize("hasAuthority('team:manage')")
    @Operation(summary = "Update a member role")
    public ApiResponse<MemberResponse> updateRole(@PathVariable String id, @Valid @RequestBody UpdateMemberRoleRequest request) {
        return ApiResponse.ok("Member role updated", teamService.updateRole(id, request));
    }

    @DeleteMapping("/team/members/{id}")
    @PreAuthorize("hasAuthority('team:manage')")
    @Operation(summary = "Disable a member")
    public ApiResponse<Void> disable(@PathVariable String id) {
        teamService.disableMember(id);
        return ApiResponse.ok("Member disabled", null);
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('role:read')")
    @Operation(summary = "List organization roles and permissions")
    public ApiResponse<List<RoleResponse>> roles() {
        return ApiResponse.ok("Roles loaded", roleService.list());
    }

    @PatchMapping("/roles/{role}")
    @PreAuthorize("hasAuthority('role:manage')")
    @Operation(summary = "Update permissions for a role")
    public ApiResponse<RoleResponse> updateRole(@PathVariable Role role, @Valid @RequestBody UpdateRolePermissionsRequest request) {
        return ApiResponse.ok("Role permissions updated", roleService.updatePermissions(role, request));
    }
}
