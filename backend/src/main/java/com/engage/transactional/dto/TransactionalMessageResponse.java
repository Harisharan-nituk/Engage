package com.engage.transactional.dto;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.transactional.enums.TransactionalStatus;

import java.time.Instant;

public record TransactionalMessageResponse(
        String messageId,
        String name,
        String eventName,
        CampaignChannel channel,
        String subject,
        String body,
        TransactionalStatus status,
        Instant publishedAt,
        Instant createdAt
) {
}
