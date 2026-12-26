package com.engage.security;

import com.engage.organization.enums.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

public class AuthenticatedUser implements UserDetails {

    private final String userId;
    private final String email;
    private final String tenantId;
    private final String workspaceId;
    private final Role role;
    private final Set<String> permissions;

    public AuthenticatedUser(
            String userId,
            String email,
            String tenantId,
            String workspaceId,
            Role role,
            Set<String> permissions
    ) {
        this.userId = userId;
        this.email = email;
        this.tenantId = tenantId;
        this.workspaceId = workspaceId;
        this.role = role;
        this.permissions = permissions;
    }

    public String getUserId() {
        return userId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public Role getRole() {
        return role;
    }

    public Set<String> getPermissions() {
        return permissions;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return permissions.stream().map(SimpleGrantedAuthority::new).collect(Collectors.toSet());
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return email;
    }
}
