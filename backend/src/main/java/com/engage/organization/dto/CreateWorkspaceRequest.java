package com.engage.organization.dto;

import com.engage.organization.enums.WorkspaceEnvironment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateWorkspaceRequest(
        @NotBlank @Size(max = 80) String name,
        @NotNull WorkspaceEnvironment environment
) {
}
