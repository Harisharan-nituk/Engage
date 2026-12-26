package com.engage.organization.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.organization.document.OrganizationDocument;
import com.engage.organization.document.WorkspaceDocument;
import com.engage.organization.dto.CreateWorkspaceRequest;
import com.engage.organization.dto.OrganizationResponse;
import com.engage.organization.dto.UpdateOrganizationRequest;
import com.engage.organization.dto.WorkspaceResponse;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.organization.repository.WorkspaceRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final WorkspaceRepository workspaceRepository;
    private final AuditService auditService;

    public OrganizationService(
            OrganizationRepository organizationRepository,
            WorkspaceRepository workspaceRepository,
            AuditService auditService
    ) {
        this.organizationRepository = organizationRepository;
        this.workspaceRepository = workspaceRepository;
        this.auditService = auditService;
    }

    public OrganizationResponse current() {
        return toResponse(requireOrganization());
    }

    public OrganizationResponse update(UpdateOrganizationRequest request) {
        OrganizationDocument organization = requireOrganization();
        organization.setName(request.name().trim());
        if (request.campaignApprovalRequired() != null) {
            organization.setCampaignApprovalRequired(request.campaignApprovalRequired());
        }
        if (request.maxMessagesPerCustomerPerDay() != null) {
            organization.setMaxMessagesPerCustomerPerDay(Math.max(request.maxMessagesPerCustomerPerDay(), 0));
        }
        if (request.quietHoursEnabled() != null) {
            organization.setQuietHoursEnabled(request.quietHoursEnabled());
        }
        if (request.quietHoursStartHour() != null) {
            organization.setQuietHoursStartHour(clampHour(request.quietHoursStartHour()));
        }
        if (request.quietHoursEndHour() != null) {
            organization.setQuietHoursEndHour(clampHour(request.quietHoursEndHour()));
        }
        if (request.timezone() != null && !request.timezone().isBlank()) {
            organization.setTimezone(request.timezone().trim());
        }
        if (request.allowedIps() != null) {
            organization.setAllowedIps(request.allowedIps().stream().map(String::trim).filter(item -> !item.isBlank()).toList());
        }
        organization = organizationRepository.save(organization);
        auditService.recordCurrent("ORGANIZATION_UPDATED", "organization", organization.getId(), Map.of("name", organization.getName()));
        return toResponse(organization);
    }

    public List<WorkspaceResponse> listWorkspaces() {
        return workspaceRepository.findByTenantIdOrderByCreatedAtAsc(TenantContext.requireTenantId())
                .stream()
                .map(this::toWorkspace)
                .toList();
    }

    public WorkspaceResponse createWorkspace(CreateWorkspaceRequest request) {
        String tenantId = TenantContext.requireTenantId();
        String name = request.name().trim();
        if (workspaceRepository.existsByTenantIdAndName(tenantId, name)) {
            throw ApiException.conflict("A workspace with this name already exists");
        }
        WorkspaceDocument workspace = new WorkspaceDocument();
        workspace.setTenantId(tenantId);
        workspace.setName(name);
        workspace.setEnvironment(request.environment());
        workspace.setDefaultWorkspace(false);
        workspace = workspaceRepository.save(workspace);
        auditService.recordCurrent("WORKSPACE_CREATED", "workspace", workspace.getId(), Map.of("name", workspace.getName()));
        return toWorkspace(workspace);
    }

    private int clampHour(int hour) {
        if (hour < 0 || hour > 23) {
            throw ApiException.badRequest("Quiet hours must use hours from 0 to 23");
        }
        return hour;
    }

    private OrganizationDocument requireOrganization() {
        return organizationRepository.findById(TenantContext.requireTenantId())
                .orElseThrow(() -> ApiException.notFound("Organization not found"));
    }

    private OrganizationResponse toResponse(OrganizationDocument organization) {
        return new OrganizationResponse(
                organization.getId(),
                organization.getName(),
                organization.getSlug(),
                organization.getStatus(),
                organization.isCampaignApprovalRequired(),
                organization.getMaxMessagesPerCustomerPerDay(),
                organization.isQuietHoursEnabled(),
                organization.getQuietHoursStartHour(),
                organization.getQuietHoursEndHour(),
                organization.getTimezone() == null ? "UTC" : organization.getTimezone(),
                organization.getAllowedIps() == null ? java.util.List.of() : organization.getAllowedIps(),
                organization.getCreatedAt(),
                organization.getUpdatedAt()
        );
    }

    private WorkspaceResponse toWorkspace(WorkspaceDocument workspace) {
        return new WorkspaceResponse(
                workspace.getId(),
                workspace.getName(),
                workspace.getEnvironment(),
                workspace.isDefaultWorkspace(),
                workspace.getCreatedAt()
        );
    }
}
