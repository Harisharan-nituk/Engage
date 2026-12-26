package com.engage.suppression.dto;

import com.engage.campaign.enums.CampaignChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SaveSuppressionRequest(
        @NotNull CampaignChannel channel,
        @NotBlank @Size(max = 200) String destination,
        @Size(max = 160) String reason,
        @Size(max = 120) String customerId
) {
}
