package com.engage.tracking.repository;

import com.engage.delivery.enums.DeliverySourceType;
import com.engage.tracking.document.MessageEngagementDocument;
import com.engage.tracking.enums.EngagementKind;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MessageEngagementRepository extends MongoRepository<MessageEngagementDocument, String> {
    List<MessageEngagementDocument> findByTenantId(String tenantId);

    List<MessageEngagementDocument> findByTenantIdAndSourceTypeAndSourceId(String tenantId, DeliverySourceType sourceType, String sourceId);

    List<MessageEngagementDocument> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(String tenantId, String customerId);

    boolean existsByTenantIdAndDeliveryIdAndKind(String tenantId, String deliveryId, EngagementKind kind);

    long countByTenantIdAndSourceTypeAndSourceIdAndKind(String tenantId, DeliverySourceType sourceType, String sourceId, EngagementKind kind);
}
