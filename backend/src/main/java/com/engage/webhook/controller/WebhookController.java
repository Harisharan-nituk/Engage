package com.engage.webhook.controller;

import com.engage.common.api.ApiResponse;
import com.engage.webhook.dto.SaveWebhookRequest;
import com.engage.webhook.dto.WebhookAttemptResponse;
import com.engage.webhook.dto.WebhookResponse;
import com.engage.webhook.service.WebhookService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('apikeys:manage') or hasAuthority('organization:manage')")
    public ApiResponse<List<WebhookResponse>> list() {
        return ApiResponse.ok("Webhooks loaded", webhookService.list());
    }

    @GetMapping("/attempts")
    @PreAuthorize("hasAuthority('apikeys:manage') or hasAuthority('organization:manage')")
    public ApiResponse<List<WebhookAttemptResponse>> attempts() {
        return ApiResponse.ok("Webhook attempts loaded from stored records", webhookService.attempts());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('apikeys:manage') or hasAuthority('organization:manage')")
    public ApiResponse<WebhookResponse> save(@Valid @RequestBody SaveWebhookRequest request) {
        return ApiResponse.ok("Webhook saved. The secret is returned only once.", webhookService.save(request));
    }
}
