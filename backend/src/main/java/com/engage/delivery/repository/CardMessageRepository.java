package com.engage.delivery.repository;

import com.engage.delivery.document.CardMessageDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CardMessageRepository extends MongoRepository<CardMessageDocument, String> {
    List<CardMessageDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    List<CardMessageDocument> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(String tenantId, String customerId);
}
