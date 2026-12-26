package com.engage.campaign.dto;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.campaign.enums.CampaignKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCampaignRequest(
        @NotBlank @Size(max = 80) String name,
        @NotNull CampaignChannel channel,
        @NotBlank String segmentId,
        @Size(max = 160) String subject,
        @NotBlank @Size(max = 4000) String body,
        Integer holdoutPercent,
        CampaignKind kind,
        @Size(max = 80) String triggerEventName,
        Integer intervalHours,
        @Size(max = 80) String conversionEventName,
        Integer conversionWindowHours,
        @Size(max = 160) String variantBSubject,
        @Size(max = 4000) String variantBBody,
        Integer variantBPercent,
        Boolean optimizeSendTime,
        String subscriptionGroupId,
        Double geofenceLatitude,
        Double geofenceLongitude,
        Integer geofenceRadiusMeters,
        String displayType,
        String couponPoolId,
        java.util.Map<String, String> localeSubjects,
        java.util.Map<String, String> localeBodies,
        java.util.List<java.util.Map<String, String>> contentBlocks
) {
}
