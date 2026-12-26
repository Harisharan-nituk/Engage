package com.engage.analytics.dto;

public record CampaignAnalyticsItemResponse(
        String campaignId,
        String name,
        String channel,
        String status,
        long audienceCount,
        boolean deliveryAttempted,
        long sent,
        long failed,
        long skipped,
        long opens,
        long clicks,
        long unsubscribes,
        long conversions
) {
}
