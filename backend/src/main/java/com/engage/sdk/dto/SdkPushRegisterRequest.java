package com.engage.sdk.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SdkPushRegisterRequest(
        @NotBlank String customerId,
        @NotBlank @Size(max = 400) String pushToken,
        @Size(max = 40) String platform
) {
}
