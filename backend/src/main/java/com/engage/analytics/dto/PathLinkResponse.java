package com.engage.analytics.dto;

public record PathLinkResponse(
        String source,
        String target,
        long customers
) {
}
