package com.engage.journey.dto;

import com.engage.journey.enums.JourneyStepType;
import jakarta.validation.constraints.NotNull;

public record JourneyStepRequest(
        @NotNull JourneyStepType type,
        Integer waitHours,
        String campaignId,
        String eventName
) {
}
