package com.engage.personalization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PreviewPersonalizationRequest(
        @NotBlank String customerId,
        @Size(max = 160) String subject,
        @NotBlank @Size(max = 4000) String body
) {
}
