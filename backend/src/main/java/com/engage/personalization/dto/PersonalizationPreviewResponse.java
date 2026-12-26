package com.engage.personalization.dto;

import java.util.List;

public record PersonalizationPreviewResponse(
        String customerId,
        String subject,
        String body,
        List<String> missingTokens
) {
}
