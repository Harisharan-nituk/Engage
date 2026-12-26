package com.engage.organization.dto;

import com.engage.organization.enums.Role;

import java.util.Set;

public record RoleResponse(Role role, Set<String> permissions) {
}
