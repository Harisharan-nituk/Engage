package com.engage.template.repository;

import com.engage.template.document.MessageTemplateDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MessageTemplateRepository extends MongoRepository<MessageTemplateDocument, String> {
    Optional<MessageTemplateDocument> findByTenantIdAndTemplateId(String tenantId, String templateId);

    List<MessageTemplateDocument> findByTenantIdOrderByUpdatedAtDesc(String tenantId);

    long countByTenantId(String tenantId);
}
