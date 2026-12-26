package com.engage.webhook.repository;

import com.engage.webhook.document.WebhookEndpointDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface WebhookEndpointRepository extends MongoRepository<WebhookEndpointDocument, String> {
    List<WebhookEndpointDocument> findByTenantIdOrderByUpdatedAtDesc(String tenantId);

    List<WebhookEndpointDocument> findByTenantIdAndEnabledTrue(String tenantId);

    Optional<WebhookEndpointDocument> findByTenantIdAndWebhookId(String tenantId, String webhookId);
}
