package com.engage.customer.repository;

import com.engage.customer.document.CustomAttributeDefinitionDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CustomAttributeDefinitionRepository extends MongoRepository<CustomAttributeDefinitionDocument, String> {
    List<CustomAttributeDefinitionDocument> findByTenantIdOrderByKeyAsc(String tenantId);

    Optional<CustomAttributeDefinitionDocument> findByTenantIdAndKey(String tenantId, String key);
}
