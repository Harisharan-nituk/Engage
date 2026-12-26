package com.engage.delivery.dto;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.enums.DeliveryStatus;

import java.time.Instant;

public record DeliveryLogResponse(
        String deliveryId,
        DeliverySourceType sourceType,
        String sourceId,
        String customerId,
        CampaignChannel channel,
        DeliveryStatus status,
        String destination,
        String providerMessageId,
        String error,
        String renderedSubject,
        String renderedBody,
        Instant createdAt
) {
}
