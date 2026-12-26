package com.engage.inform.dto;

import com.engage.campaign.enums.CampaignChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InformSendRequest(
        @NotBlank String customerId,
        @NotNull CampaignChannel channel,
        @Size(max = 160) String subject,
        @NotBlank @Size(max = 4000) String body
) {
}
