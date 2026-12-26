package com.engage.journey.repository;

import com.engage.journey.document.JourneyDocument;
import com.engage.journey.enums.JourneyStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface JourneyRepository extends MongoRepository<JourneyDocument, String> {
    Optional<JourneyDocument> findByTenantIdAndJourneyId(String tenantId, String journeyId);

    List<JourneyDocument> findByTenantIdOrderByUpdatedAtDesc(String tenantId);

    long countByTenantId(String tenantId);

    long countByTenantIdAndStatus(String tenantId, JourneyStatus status);
}
