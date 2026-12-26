package com.engage.webhook.service;

import com.engage.audit.service.AuditService;
import com.engage.channel.service.SecretEncryptor;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.common.util.Hashing;
import com.engage.webhook.document.WebhookAttemptDocument;
import com.engage.webhook.document.WebhookEndpointDocument;
import com.engage.webhook.dto.SaveWebhookRequest;
import com.engage.webhook.dto.WebhookAttemptResponse;
import com.engage.webhook.dto.WebhookResponse;
import com.engage.webhook.repository.WebhookAttemptRepository;
import com.engage.webhook.repository.WebhookEndpointRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class WebhookService {

    private final WebhookEndpointRepository endpointRepository;
    private final WebhookAttemptRepository attemptRepository;
    private final SecretEncryptor secretEncryptor;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public WebhookService(
            WebhookEndpointRepository endpointRepository,
            WebhookAttemptRepository attemptRepository,
            SecretEncryptor secretEncryptor,
            ObjectMapper objectMapper,
            AuditService auditService
    ) {
        this.endpointRepository = endpointRepository;
        this.attemptRepository = attemptRepository;
        this.secretEncryptor = secretEncryptor;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    public List<WebhookResponse> list() {
        return endpointRepository.findByTenantIdOrderByUpdatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<WebhookAttemptResponse> attempts() {
        return attemptRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId()).stream()
                .limit(50)
                .map(item -> new WebhookAttemptResponse(
                        item.getWebhookId(), item.getEventName(), item.getStatus(), item.getHttpStatus(), item.getError(), item.getCreatedAt()))
                .toList();
    }

    public WebhookResponse save(SaveWebhookRequest request) {
        String tenantId = TenantContext.requireTenantId();
        String url = request.url().trim();
        if (!url.startsWith("https://") && !url.startsWith("http://127.0.0.1") && !url.startsWith("http://localhost")) {
            throw ApiException.badRequest("Webhook URL must use HTTPS, or HTTP on localhost for local testing");
        }
        WebhookEndpointDocument endpoint = new WebhookEndpointDocument();
        endpoint.setTenantId(tenantId);
        endpoint.setWebhookId("whk_" + UUID.randomUUID().toString().replace("-", ""));
        endpoint.setUrl(url);
        endpoint.setEnabled(request.enabled() == null || request.enabled());
        endpoint.setEvents(request.events() == null || request.events().isEmpty()
                ? List.of("message.sent", "message.open", "message.click", "message.unsubscribe")
                : request.events());
        String secret = Hashing.randomToken();
        endpoint.setEncryptedSecret(secretEncryptor.encrypt(secret));
        endpoint = endpointRepository.save(endpoint);
        auditService.recordCurrent("WEBHOOK_CREATED", "webhook", endpoint.getWebhookId(), Map.of("url", url));
        return toResponse(endpoint).withSecret(secret);
    }

    public void dispatch(String tenantId, String eventName, Map<String, String> payload) {
        for (WebhookEndpointDocument endpoint : endpointRepository.findByTenantIdAndEnabledTrue(tenantId)) {
            if (endpoint.getEvents() != null && !endpoint.getEvents().isEmpty() && !endpoint.getEvents().contains(eventName)) {
                continue;
            }
            WebhookAttemptDocument attempt = new WebhookAttemptDocument();
            attempt.setTenantId(tenantId);
            attempt.setWebhookId(endpoint.getWebhookId());
            attempt.setEventName(eventName);
            try {
                String body = objectMapper.writeValueAsString(Map.of("event", eventName, "data", payload));
                String secret = secretEncryptor.decrypt(endpoint.getEncryptedSecret());
                HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint.getUrl()))
                        .timeout(Duration.ofSeconds(8))
                        .header("Content-Type", "application/json")
                        .header("X-Engage-Signature", hmac(secret, body))
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                attempt.setHttpStatus(response.statusCode());
                attempt.setStatus(response.statusCode() >= 200 && response.statusCode() < 300 ? "DELIVERED" : "FAILED");
                if (!"DELIVERED".equals(attempt.getStatus())) {
                    attempt.setError("Webhook returned " + response.statusCode());
                }
            } catch (Exception exception) {
                attempt.setStatus("FAILED");
                attempt.setError(exception.getMessage());
            }
            attemptRepository.save(attempt);
        }
    }

    private String hmac(String secret, String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to sign webhook payload", exception);
        }
    }

    private WebhookResponse toResponse(WebhookEndpointDocument endpoint) {
        return new WebhookResponse(
                endpoint.getWebhookId(),
                endpoint.getUrl(),
                endpoint.isEnabled(),
                endpoint.getEvents(),
                endpoint.getEncryptedSecret() != null,
                null,
                endpoint.getCreatedAt()
        );
    }
}
