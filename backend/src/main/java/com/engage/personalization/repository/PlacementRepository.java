package com.engage.personalization.repository;

import com.engage.personalization.document.PlacementDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PlacementRepository extends MongoRepository<PlacementDocument, String> {
    List<PlacementDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    java.util.Optional<PlacementDocument> findByTenantIdAndPlacementId(String tenantId, String placementId);
}
