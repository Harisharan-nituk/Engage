package com.engage.webhook.repository;

import com.engage.webhook.document.WebhookAttemptDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface WebhookAttemptRepository extends MongoRepository<WebhookAttemptDocument, String> {
    List<WebhookAttemptDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
