package com.engage.calculated.repository;

import com.engage.calculated.document.CalculatedAttributeDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CalculatedAttributeRepository extends MongoRepository<CalculatedAttributeDocument, String> {
    List<CalculatedAttributeDocument> findByTenantIdOrderByKeyAsc(String tenantId);

    Optional<CalculatedAttributeDocument> findByTenantIdAndKey(String tenantId, String key);
}
