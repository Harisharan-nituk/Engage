package com.engage.channel.dto;

import com.engage.channel.enums.ChannelProvider;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SaveChannelConfigRequest(
        @NotNull ChannelProvider provider,
        @Size(max = 200) String senderIdentity,
        @Size(max = 300) String endpoint,
        @Size(max = 4000) String credential,
        boolean enabled
) {
}
