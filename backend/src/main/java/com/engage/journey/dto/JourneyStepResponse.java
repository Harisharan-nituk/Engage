package com.engage.journey.dto;

import com.engage.journey.enums.JourneyStepType;

public record JourneyStepResponse(
        JourneyStepType type,
        Integer waitHours,
        String campaignId,
        String campaignName,
        String eventName
) {
}
