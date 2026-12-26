package com.engage.customer.repository;

import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.enums.ProfileStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerProfileRepository extends MongoRepository<CustomerProfileDocument, String> {
    Optional<CustomerProfileDocument> findByTenantIdAndCustomerId(String tenantId, String customerId);

    List<CustomerProfileDocument> findByTenantIdAndStatus(String tenantId, ProfileStatus status);

    long countByTenantIdAndStatus(String tenantId, ProfileStatus status);
}
