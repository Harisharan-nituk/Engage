package com.engage.transactional.repository;

import com.engage.transactional.document.TransactionalMessageDocument;
import com.engage.transactional.enums.TransactionalStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TransactionalMessageRepository extends MongoRepository<TransactionalMessageDocument, String> {
    Optional<TransactionalMessageDocument> findByTenantIdAndMessageId(String tenantId, String messageId);

    List<TransactionalMessageDocument> findByTenantIdOrderByUpdatedAtDesc(String tenantId);

    List<TransactionalMessageDocument> findByTenantIdAndEventNameAndStatus(String tenantId, String eventName, TransactionalStatus status);

    long countByTenantId(String tenantId);

    long countByTenantIdAndStatus(String tenantId, TransactionalStatus status);
}
