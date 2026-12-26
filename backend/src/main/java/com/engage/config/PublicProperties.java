package com.engage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "engage.public")
public record PublicProperties(
        String apiBaseUrl,
        String appBaseUrl
) {
}
