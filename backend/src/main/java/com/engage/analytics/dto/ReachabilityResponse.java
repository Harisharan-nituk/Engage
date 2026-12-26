package com.engage.analytics.dto;

public record ReachabilityResponse(
        long activeProfiles,
        long withEmail,
        long withPhone,
        long withPushToken,
        long withWebPush,
        long emailOptedOut,
        long smsOptedOut,
        long pushOptedOut
) {
}
