package com.engage.organization.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.organization.document.RoleDefinitionDocument;
import com.engage.organization.dto.RoleResponse;
import com.engage.organization.dto.UpdateRolePermissionsRequest;
import com.engage.organization.enums.Role;
import com.engage.organization.repository.RoleDefinitionRepository;
import com.engage.security.Permission;
import org.springframework.stereotype.Service;

import java.lang.reflect.Field;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RoleService {

    private final RoleDefinitionRepository roleDefinitionRepository;
    private final AuditService auditService;
    private final Set<String> knownPermissions;

    public RoleService(RoleDefinitionRepository roleDefinitionRepository, AuditService auditService) {
        this.roleDefinitionRepository = roleDefinitionRepository;
        this.auditService = auditService;
        this.knownPermissions = loadKnownPermissions();
    }

    public List<RoleResponse> list() {
        return roleDefinitionRepository.findByTenantIdOrderByRoleAsc(TenantContext.requireTenantId())
                .stream()
                .map(definition -> new RoleResponse(definition.getRole(), definition.getPermissions()))
                .toList();
    }

    public RoleResponse updatePermissions(Role role, UpdateRolePermissionsRequest request) {
        if (role == Role.SUPER_ADMIN) {
            throw ApiException.badRequest("SUPER_ADMIN permissions are managed by the platform");
        }
        for (String permission : request.permissions()) {
            if (!knownPermissions.contains(permission)) {
                throw ApiException.badRequest("Unknown permission: " + permission);
            }
        }
        if (role == Role.ORGANIZATION_ADMIN && !request.permissions().contains(Permission.TEAM_MANAGE)) {
            throw ApiException.badRequest("Organization administrators must retain team management permission");
        }

        RoleDefinitionDocument definition = roleDefinitionRepository
                .findByTenantIdAndRole(TenantContext.requireTenantId(), role)
                .orElseThrow(() -> ApiException.notFound("Role not found"));
        definition.setPermissions(new LinkedHashSet<>(request.permissions()));
        definition = roleDefinitionRepository.save(definition);
        auditService.recordCurrent("ROLE_PERMISSIONS_UPDATED", "role", role.name(), Map.of("permissionCount", definition.getPermissions().size()));
        return new RoleResponse(definition.getRole(), definition.getPermissions());
    }

    private Set<String> loadKnownPermissions() {
        Set<String> permissions = new LinkedHashSet<>();
        for (Field field : Permission.class.getDeclaredFields()) {
            if (field.getType().equals(String.class)) {
                try {
                    permissions.add((String) field.get(null));
                } catch (IllegalAccessException ex) {
                    throw new IllegalStateException("Unable to load permission catalog", ex);
                }
            }
        }
        return permissions;
    }
}
