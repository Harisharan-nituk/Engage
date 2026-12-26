package com.engage.customer.repository;

import com.engage.customer.document.IdentityConflictDocument;
import com.engage.customer.enums.ConflictStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface IdentityConflictRepository extends MongoRepository<IdentityConflictDocument, String> {
    List<IdentityConflictDocument> findByTenantIdAndStatusOrderByCreatedAtDesc(String tenantId, ConflictStatus status);

    Optional<IdentityConflictDocument> findByIdAndTenantId(String id, String tenantId);

    long countByTenantIdAndStatus(String tenantId, ConflictStatus status);
}
