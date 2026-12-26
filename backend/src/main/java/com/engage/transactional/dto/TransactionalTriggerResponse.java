package com.engage.transactional.dto;

import com.engage.campaign.enums.CampaignChannel;

import java.time.Instant;

public record TransactionalTriggerResponse(
        String triggerId,
        String messageId,
        String messageName,
        String customerId,
        String eventId,
        String eventName,
        CampaignChannel channel,
        boolean deliveryAttempted,
        boolean skippedDueToConsent,
        boolean skippedDueToFrequencyCap,
        Instant createdAt
) {
}
