package com.engage.segment.repository;

import com.engage.segment.document.SegmentDocument;
import com.engage.segment.enums.SegmentStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SegmentRepository extends MongoRepository<SegmentDocument, String> {
    Optional<SegmentDocument> findByTenantIdAndSegmentId(String tenantId, String segmentId);

    List<SegmentDocument> findByTenantIdAndStatusOrderByUpdatedAtDesc(String tenantId, SegmentStatus status);

    long countByTenantIdAndStatus(String tenantId, SegmentStatus status);
}
