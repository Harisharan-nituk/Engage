package com.engage.customer.dto;

import jakarta.validation.constraints.Size;

public record SaveDeviceRequest(
        @Size(max = 400) String pushToken,
        @Size(max = 500) String webPushEndpoint,
        @Size(max = 200) String webPushP256dh,
        @Size(max = 200) String webPushAuth
) {
}
