package com.engage.webhook.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SaveWebhookRequest(
        @NotBlank @Size(max = 500) String url,
        Boolean enabled,
        List<String> events
) {
}
