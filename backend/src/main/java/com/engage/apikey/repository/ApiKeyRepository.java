package com.engage.apikey.repository;

import com.engage.apikey.document.ApiKeyDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ApiKeyRepository extends MongoRepository<ApiKeyDocument, String> {
    Optional<ApiKeyDocument> findByKeyHash(String keyHash);

    Optional<ApiKeyDocument> findByTenantIdAndKeyId(String tenantId, String keyId);

    List<ApiKeyDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
