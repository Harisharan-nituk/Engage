package com.engage.feedback.controller;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.common.api.ApiResponse;
import com.engage.common.exception.ApiException;
import com.engage.suppression.dto.SaveSuppressionRequest;
import com.engage.suppression.dto.SuppressionResponse;
import com.engage.suppression.service.SuppressionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/feedback")
public class FeedbackController {

    private final SuppressionService suppressionService;

    public FeedbackController(SuppressionService suppressionService) {
        this.suppressionService = suppressionService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('consent:manage') or hasAuthority('channels:configure')")
    public ApiResponse<SuppressionResponse> ingest(@RequestBody Map<String, String> request) {
        String type = request.get("type") == null ? "" : request.get("type").trim().toUpperCase(Locale.ROOT);
        if (!type.equals("BOUNCE") && !type.equals("COMPLAINT") && !type.equals("UNSUBSCRIBE")) {
            throw ApiException.badRequest("type must be BOUNCE, COMPLAINT, or UNSUBSCRIBE");
        }
        CampaignChannel channel;
        try {
            channel = CampaignChannel.valueOf(request.getOrDefault("channel", "EMAIL").trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("Unknown channel");
        }
        String destination = request.get("destination");
        if (destination == null || destination.isBlank()) {
            throw ApiException.badRequest("destination is required");
        }
        return ApiResponse.ok(
                "Provider feedback stored as a suppression",
                suppressionService.save(new SaveSuppressionRequest(channel, destination, type.toLowerCase(Locale.ROOT), request.get("customerId")))
        );
    }
}
