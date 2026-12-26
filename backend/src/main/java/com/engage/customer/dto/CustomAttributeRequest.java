package com.engage.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomAttributeRequest(
        @NotBlank @Pattern(regexp = "^[a-z][a-z0-9_]{1,39}$") String key,
        @NotBlank @Size(max = 80) String label,
        @NotBlank String dataType
) {
}
