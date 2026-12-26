package com.engage.transactional.repository;

import com.engage.transactional.document.TransactionalTriggerDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;

public interface TransactionalTriggerRepository extends MongoRepository<TransactionalTriggerDocument, String> {
    List<TransactionalTriggerDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    long countByTenantIdAndCustomerIdAndCreatedAtGreaterThanEqualAndSkippedDueToConsentFalseAndSkippedDueToFrequencyCapFalse(
            String tenantId,
            String customerId,
            Instant createdAt
    );
}
