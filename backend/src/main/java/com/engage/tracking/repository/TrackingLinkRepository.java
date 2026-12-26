package com.engage.tracking.repository;

import com.engage.tracking.document.TrackingLinkDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface TrackingLinkRepository extends MongoRepository<TrackingLinkDocument, String> {
    Optional<TrackingLinkDocument> findByToken(String token);

    java.util.List<TrackingLinkDocument> findByTenantId(String tenantId);
}
