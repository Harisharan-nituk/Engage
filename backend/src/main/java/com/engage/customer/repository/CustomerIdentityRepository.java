package com.engage.customer.repository;

import com.engage.customer.document.CustomerIdentityDocument;
import com.engage.customer.enums.IdentityType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerIdentityRepository extends MongoRepository<CustomerIdentityDocument, String> {
    Optional<CustomerIdentityDocument> findByTenantIdAndTypeAndValue(String tenantId, IdentityType type, String value);

    List<CustomerIdentityDocument> findByTenantIdAndCustomerId(String tenantId, String customerId);
}
