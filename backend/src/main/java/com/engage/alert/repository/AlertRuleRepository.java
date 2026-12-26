package com.engage.alert.repository;

import com.engage.alert.document.AlertRuleDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AlertRuleRepository extends MongoRepository<AlertRuleDocument, String> {
    List<AlertRuleDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
