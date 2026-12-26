package com.engage.organization.dto;

import com.engage.organization.enums.WorkspaceEnvironment;

import java.time.Instant;

public record WorkspaceResponse(
        String id,
        String name,
        WorkspaceEnvironment environment,
        boolean defaultWorkspace,
        Instant createdAt
) {
}
