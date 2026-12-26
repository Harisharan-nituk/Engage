package com.engage.organization.dto;

import com.engage.organization.enums.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleRequest(@NotNull Role role) {
}
