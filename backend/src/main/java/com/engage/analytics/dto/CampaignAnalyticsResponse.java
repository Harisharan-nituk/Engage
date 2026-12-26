package com.engage.analytics.dto;

import java.util.List;

public record CampaignAnalyticsResponse(
        long campaigns,
        long publishedCampaigns,
        long publishedAudience,
        long campaignsWithDeliveryAttempted,
        long sent,
        long opens,
        long clicks,
        long conversions,
        List<CampaignAnalyticsItemResponse> items
) {
}
