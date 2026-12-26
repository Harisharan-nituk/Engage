package com.engage.subscription.repository;

import com.engage.subscription.document.SubscriptionMembershipDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface SubscriptionMembershipRepository extends MongoRepository<SubscriptionMembershipDocument, String> {
    Optional<SubscriptionMembershipDocument> findByTenantIdAndGroupIdAndCustomerId(String tenantId, String groupId, String customerId);
}
