package com.engage.customer.dto;

import jakarta.validation.constraints.NotBlank;

public record ResolveConflictRequest(
        @NotBlank String action,
        String survivingCustomerId
) {
}
