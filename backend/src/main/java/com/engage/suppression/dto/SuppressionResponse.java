package com.engage.suppression.dto;

import com.engage.campaign.enums.CampaignChannel;

import java.time.Instant;

public record SuppressionResponse(
        CampaignChannel channel,
        String destination,
        String reason,
        String customerId,
        Instant createdAt
) {
}
