package com.engage.channel.dto;

import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;

import java.time.Instant;

public record ChannelConfigResponse(
        ChannelType channel,
        ChannelProvider provider,
        String senderIdentity,
        String endpoint,
        boolean enabled,
        boolean configured,
        boolean credentialPresent,
        boolean deliveryAdapterAvailable,
        boolean deliveryReady,
        Instant updatedAt
) {
}
