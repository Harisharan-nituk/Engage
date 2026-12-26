package com.engage.organization.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record UpdateRolePermissionsRequest(@NotEmpty Set<String> permissions) {
}
