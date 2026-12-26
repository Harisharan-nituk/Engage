package com.engage.delivery.repository;

import com.engage.delivery.document.InAppMessageDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface InAppMessageRepository extends MongoRepository<InAppMessageDocument, String> {
    List<InAppMessageDocument> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(String tenantId, String customerId);

    List<InAppMessageDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<InAppMessageDocument> findByTenantIdAndMessageId(String tenantId, String messageId);
}
