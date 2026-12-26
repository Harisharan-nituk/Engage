package com.engage.delivery.repository;

import com.engage.delivery.document.OnSiteMessageDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface OnSiteMessageRepository extends MongoRepository<OnSiteMessageDocument, String> {
    List<OnSiteMessageDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    List<OnSiteMessageDocument> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(String tenantId, String customerId);
}
