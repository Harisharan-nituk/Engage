package com.engage.journey.repository;

import com.engage.journey.document.JourneyEnrollmentDocument;
import com.engage.journey.enums.EnrollmentStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface JourneyEnrollmentRepository extends MongoRepository<JourneyEnrollmentDocument, String> {
    Optional<JourneyEnrollmentDocument> findByTenantIdAndJourneyIdAndCustomerId(String tenantId, String journeyId, String customerId);

    List<JourneyEnrollmentDocument> findByTenantIdAndJourneyIdOrderByEnrolledAtDesc(String tenantId, String journeyId);

    List<JourneyEnrollmentDocument> findByTenantIdAndCustomerId(String tenantId, String customerId);

    List<JourneyEnrollmentDocument> findByTenantIdAndCustomerIdAndStatusNot(String tenantId, String customerId, EnrollmentStatus status);

    long countByTenantIdAndJourneyId(String tenantId, String journeyId);
}
