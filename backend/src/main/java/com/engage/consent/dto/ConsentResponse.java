package com.engage.consent.dto;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.consent.enums.ConsentStatus;

import java.time.Instant;

public record ConsentResponse(
        String customerId,
        CampaignChannel channel,
        ConsentStatus status,
        Instant updatedAt
) {
}
