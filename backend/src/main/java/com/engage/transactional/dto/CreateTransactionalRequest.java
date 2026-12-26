package com.engage.transactional.dto;

import com.engage.campaign.enums.CampaignChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTransactionalRequest(
        @NotBlank @Size(max = 80) String name,
        @NotBlank @Size(max = 80) String eventName,
        @NotNull CampaignChannel channel,
        @Size(max = 160) String subject,
        @NotBlank @Size(max = 4000) String body
) {
}
