package com.engage.campaign.dto;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.campaign.enums.CampaignKind;
import com.engage.campaign.enums.CampaignStatus;

import java.time.Instant;

public record CampaignResponse(
        String campaignId,
        String name,
        CampaignChannel channel,
        CampaignKind kind,
        String triggerEventName,
        Integer intervalHours,
        Instant nextRunAt,
        String conversionEventName,
        Integer conversionWindowHours,
        String variantBSubject,
        String variantBBody,
        int variantBPercent,
        boolean optimizeSendTime,
        String subscriptionGroupId,
        String displayType,
        String couponPoolId,
        java.util.Map<String, String> localeSubjects,
        java.util.Map<String, String> localeBodies,
        Double geofenceLatitude,
        Double geofenceLongitude,
        Integer geofenceRadiusMeters,
        String segmentId,
        String segmentName,
        String subject,
        String body,
        CampaignStatus status,
        long audienceCount,
        int holdoutPercent,
        long holdoutCount,
        boolean deliveryAttempted,
        boolean channelConfigured,
        boolean deliveryConfigured,
        Instant approvedAt,
        Instant publishedAt,
        Instant createdAt,
        java.util.List<java.util.Map<String, String>> contentBlocks
) {
}
