package com.engage.subscription.repository;

import com.engage.subscription.document.SubscriptionGroupDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionGroupRepository extends MongoRepository<SubscriptionGroupDocument, String> {
    List<SubscriptionGroupDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<SubscriptionGroupDocument> findByTenantIdAndGroupId(String tenantId, String groupId);
}
