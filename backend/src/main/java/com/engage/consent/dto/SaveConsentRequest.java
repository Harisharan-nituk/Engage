package com.engage.consent.dto;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.consent.enums.ConsentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SaveConsentRequest(
        @NotBlank String customerId,
        @NotNull CampaignChannel channel,
        @NotNull ConsentStatus status
) {
}
