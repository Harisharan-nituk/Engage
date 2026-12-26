package com.engage.channel.controller;

import com.engage.channel.dto.ChannelConfigResponse;
import com.engage.channel.dto.ChannelOverviewResponse;
import com.engage.channel.dto.SaveChannelConfigRequest;
import com.engage.channel.enums.ChannelType;
import com.engage.channel.service.ChannelConfigService;
import com.engage.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/channels")
@Tag(name = "Channels")
public class ChannelConfigController {

    private final ChannelConfigService channelConfigService;

    public ChannelConfigController(ChannelConfigService channelConfigService) {
        this.channelConfigService = channelConfigService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('channels:read') or hasAuthority('channels:configure')")
    @Operation(summary = "List channel configuration for the current organization")
    public ApiResponse<List<ChannelConfigResponse>> list() {
        return ApiResponse.ok("Channels loaded", channelConfigService.list());
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('channels:read') or hasAuthority('channels:configure')")
    @Operation(summary = "Count stored channel configurations")
    public ApiResponse<ChannelOverviewResponse> overview() {
        return ApiResponse.ok("Channel overview loaded", channelConfigService.overview());
    }

    @GetMapping("/{channel}")
    @PreAuthorize("hasAuthority('channels:read') or hasAuthority('channels:configure')")
    @Operation(summary = "Load one channel configuration")
    public ApiResponse<ChannelConfigResponse> get(@PathVariable ChannelType channel) {
        return ApiResponse.ok("Channel loaded", channelConfigService.get(channel));
    }

    @PutMapping("/{channel}")
    @PreAuthorize("hasAuthority('channels:configure')")
    @Operation(summary = "Store channel settings and mark the adapter ready when configuration is complete")
    public ApiResponse<ChannelConfigResponse> save(
            @PathVariable ChannelType channel,
            @Valid @RequestBody SaveChannelConfigRequest request
    ) {
        ChannelConfigResponse saved = channelConfigService.save(channel, request);
        String message = saved.deliveryReady()
                ? "Channel settings saved. This channel is ready to send through the configured provider."
                : "Channel settings saved. This channel is not ready to send.";
        return ApiResponse.ok(message, saved);
    }
}
