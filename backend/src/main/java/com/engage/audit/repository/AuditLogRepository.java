package com.engage.audit.repository;

import com.engage.audit.document.AuditLogDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditLogRepository extends MongoRepository<AuditLogDocument, String> {
    Page<AuditLogDocument> findByTenantId(String tenantId, Pageable pageable);
}
