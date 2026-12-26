package com.engage.template.dto;

import com.engage.campaign.enums.CampaignChannel;

import java.time.Instant;

public record TemplateResponse(
        String templateId,
        String name,
        CampaignChannel channel,
        String subject,
        String body,
        Instant createdAt,
        Instant updatedAt
) {
}
