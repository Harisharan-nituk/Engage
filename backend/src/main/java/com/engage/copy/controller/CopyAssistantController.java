package com.engage.copy.controller;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.common.api.ApiResponse;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.template.document.MessageTemplateDocument;
import com.engage.template.repository.MessageTemplateRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/copy")
public class CopyAssistantController {

    private final MessageTemplateRepository templateRepository;

    public CopyAssistantController(MessageTemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @PostMapping("/draft")
    @PreAuthorize("hasAuthority('templates:write') or hasAuthority('campaigns:write')")
    public ApiResponse<Map<String, Object>> draft(@RequestBody Map<String, String> request) {
        String channelName = request.getOrDefault("channel", "EMAIL");
        CampaignChannel channel;
        try {
            channel = CampaignChannel.valueOf(channelName);
        } catch (Exception ignored) {
            throw ApiException.badRequest("Unknown channel");
        }
        String goal = request.getOrDefault("goal", "engagement");
        String tone = request.getOrDefault("tone", "direct");
        MessageTemplateDocument example = templateRepository.findByTenantIdOrderByUpdatedAtDesc(TenantContext.requireTenantId()).stream()
                .filter(template -> template.getChannel() == channel)
                .findFirst()
                .orElse(null);
        String subject = example != null && example.getSubject() != null
                ? example.getSubject()
                : "{{firstName}}, " + goal;
        String body = example != null
                ? example.getBody()
                : "Hi {{firstName}}, this " + tone + " note is about " + goal + ". Open {{city}} updates when you are ready.";
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("channel", channel.name());
        data.put("subject", subject);
        data.put("body", body);
        data.put("source", example == null ? "tokens" : "stored-template");
        data.put("templateId", example == null ? null : example.getTemplateId());
        return ApiResponse.ok("Draft composed from stored templates and personalization tokens", data);
    }
}
