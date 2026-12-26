package com.engage.campaign.controller;

import com.engage.campaign.dto.CampaignOverviewResponse;
import com.engage.campaign.dto.CampaignResponse;
import com.engage.campaign.dto.CreateCampaignRequest;
import com.engage.campaign.service.CampaignService;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/campaigns")
@Tag(name = "Campaigns")
public class CampaignController {

    private final CampaignService campaignService;

    public CampaignController(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('campaigns:read')")
    @Operation(summary = "List campaigns for the current organization")
    public ApiResponse<List<CampaignResponse>> list() {
        return ApiResponse.ok("Campaigns loaded", campaignService.list());
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('campaigns:read')")
    @Operation(summary = "Count stored campaigns")
    public ApiResponse<CampaignOverviewResponse> overview() {
        return ApiResponse.ok("Campaign overview loaded", campaignService.overview());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('campaigns:write')")
    @Operation(summary = "Create a draft campaign targeted at a segment")
    public ApiResponse<CampaignResponse> create(@Valid @RequestBody CreateCampaignRequest request) {
        return ApiResponse.ok("Campaign created", campaignService.create(request));
    }

    @GetMapping("/{campaignId}")
    @PreAuthorize("hasAuthority('campaigns:read')")
    @Operation(summary = "Load one campaign")
    public ApiResponse<CampaignResponse> get(@PathVariable String campaignId) {
        return ApiResponse.ok("Campaign loaded", campaignService.get(campaignId));
    }

    @PatchMapping("/{campaignId}")
    @PreAuthorize("hasAuthority('campaigns:write')")
    @Operation(summary = "Update a draft campaign from the visual editor")
    public ApiResponse<CampaignResponse> update(@PathVariable String campaignId, @Valid @RequestBody CreateCampaignRequest request) {
        return ApiResponse.ok("Campaign draft saved", campaignService.update(campaignId, request));
    }

    @PostMapping("/{campaignId}/submit")
    @PreAuthorize("hasAuthority('campaigns:write')")
    @Operation(summary = "Submit a draft campaign for approval or mark it approved when approval is not required")
    public ApiResponse<CampaignResponse> submit(@PathVariable String campaignId) {
        return ApiResponse.ok("Campaign submitted", campaignService.submit(campaignId));
    }

    @PostMapping("/{campaignId}/approve")
    @PreAuthorize("hasAuthority('campaigns:approve')")
    @Operation(summary = "Approve a campaign that is waiting for approval")
    public ApiResponse<CampaignResponse> approve(@PathVariable String campaignId) {
        return ApiResponse.ok("Campaign approved", campaignService.approve(campaignId));
    }

    @PostMapping("/{campaignId}/publish")
    @PreAuthorize("hasAuthority('campaigns:publish')")
    @Operation(summary = "Publish a campaign and send when the channel is ready")
    public ApiResponse<CampaignResponse> publish(@PathVariable String campaignId) {
        CampaignResponse published = campaignService.publish(campaignId);
        String message = published.deliveryAttempted()
                ? "Campaign published and delivery was attempted for the treatment audience."
                : "Campaign published. The channel is not ready to send, so no messages were sent.";
        return ApiResponse.ok(message, published);
    }

    @PostMapping("/{campaignId}/stop")
    @PreAuthorize("hasAuthority('campaigns:publish')")
    @Operation(summary = "Stop a published campaign and cancel queued sends")
    public ApiResponse<CampaignResponse> stop(@PathVariable String campaignId) {
        return ApiResponse.ok("Campaign stopped", campaignService.stop(campaignId));
    }

    @PostMapping("/{campaignId}/clone")
    @PreAuthorize("hasAuthority('campaigns:write')")
    @Operation(summary = "Clone a campaign into a new draft")
    public ApiResponse<CampaignResponse> cloneCampaign(@PathVariable String campaignId) {
        return ApiResponse.ok("Campaign cloned as a draft", campaignService.cloneCampaign(campaignId));
    }

    @PostMapping("/{campaignId}/test-send")
    @PreAuthorize("hasAuthority('campaigns:publish')")
    @Operation(summary = "Send a campaign message to one customer for review")
    public ApiResponse<DeliveryResult> testSend(@PathVariable String campaignId, @RequestParam String customerId) {
        DeliveryResult result = campaignService.testSend(campaignId, customerId);
        String message = result.status().name().equals("SENT")
                ? "Test message accepted by the provider or inbox"
                : "Test message was not marked sent";
        return ApiResponse.ok(message, result);
    }
}
