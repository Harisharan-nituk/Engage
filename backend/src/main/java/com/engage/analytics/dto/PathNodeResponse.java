package com.engage.analytics.dto;

public record PathNodeResponse(
        String id,
        int step,
        String eventName,
        long customers,
        boolean dropOff,
        boolean entry
) {
}
