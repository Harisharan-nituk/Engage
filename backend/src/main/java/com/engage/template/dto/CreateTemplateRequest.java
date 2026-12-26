package com.engage.template.dto;

import com.engage.campaign.enums.CampaignChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTemplateRequest(
        @NotBlank @Size(max = 80) String name,
        @NotNull CampaignChannel channel,
        @Size(max = 160) String subject,
        @NotBlank @Size(max = 4000) String body
) {
}
