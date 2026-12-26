package com.engage.delivery.repository;

import com.engage.delivery.document.QueuedDeliveryDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface QueuedDeliveryRepository extends MongoRepository<QueuedDeliveryDocument, String> {
    List<QueuedDeliveryDocument> findByStatus(String status);

    List<QueuedDeliveryDocument> findByTenantIdAndSourceIdAndStatus(String tenantId, String sourceId, String status);
}
