package com.engage.delivery.repository;

import com.engage.delivery.document.DeliveryLogDocument;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.enums.DeliveryStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DeliveryLogRepository extends MongoRepository<DeliveryLogDocument, String> {
    List<DeliveryLogDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    List<DeliveryLogDocument> findByTenantIdAndSourceTypeAndSourceIdOrderByCreatedAtDesc(
            String tenantId,
            DeliverySourceType sourceType,
            String sourceId
    );

    List<DeliveryLogDocument> findByTenantIdAndCustomerIdOrderByCreatedAtDesc(String tenantId, String customerId);

    Optional<DeliveryLogDocument> findByTenantIdAndDeliveryId(String tenantId, String deliveryId);

    Optional<DeliveryLogDocument> findByTenantIdAndProviderMessageId(String tenantId, String providerMessageId);

    List<DeliveryLogDocument> findByTenantIdAndStatus(String tenantId, DeliveryStatus status);

    long countByTenantIdAndCustomerIdAndStatusAndCreatedAtGreaterThanEqual(
            String tenantId,
            String customerId,
            DeliveryStatus status,
            Instant createdAt
    );

    long countByTenantIdAndSourceTypeAndSourceIdAndStatus(
            String tenantId,
            DeliverySourceType sourceType,
            String sourceId,
            DeliveryStatus status
    );
}
