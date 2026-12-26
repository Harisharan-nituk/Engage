package com.engage.audience.repository;

import com.engage.audience.document.AudienceDestinationDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface AudienceDestinationRepository extends MongoRepository<AudienceDestinationDocument, String> {
    List<AudienceDestinationDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<AudienceDestinationDocument> findByTenantIdAndDestinationId(String tenantId, String destinationId);
}
