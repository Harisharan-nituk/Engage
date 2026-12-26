package com.engage.event.repository;

import com.engage.event.document.CustomerEventDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerEventRepository extends MongoRepository<CustomerEventDocument, String> {
    Page<CustomerEventDocument> findByTenantIdAndCustomerId(String tenantId, String customerId, Pageable pageable);

    List<CustomerEventDocument> findByTenantIdAndCustomerId(String tenantId, String customerId);

    List<CustomerEventDocument> findByTenantIdAndCustomerIdAndEventName(String tenantId, String customerId, String eventName);

    List<CustomerEventDocument> findByTenantIdAndConflictId(String tenantId, String conflictId);

    Optional<CustomerEventDocument> findByTenantIdAndEventId(String tenantId, String eventId);

    long countByTenantIdAndCustomerId(String tenantId, String customerId);

    long countByTenantId(String tenantId);

    List<CustomerEventDocument> findByTenantId(String tenantId);
}
