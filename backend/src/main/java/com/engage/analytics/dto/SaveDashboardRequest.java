package com.engage.analytics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SaveDashboardRequest(
        @NotBlank @Size(max = 80) String name,
        @NotEmpty List<String> widgets
) {
}
