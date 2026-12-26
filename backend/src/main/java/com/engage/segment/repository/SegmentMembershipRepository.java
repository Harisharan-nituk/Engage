package com.engage.segment.repository;

import com.engage.segment.document.SegmentMembershipDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SegmentMembershipRepository extends MongoRepository<SegmentMembershipDocument, String> {
    Optional<SegmentMembershipDocument> findByTenantIdAndSegmentIdAndCustomerId(String tenantId, String segmentId, String customerId);

    List<SegmentMembershipDocument> findByTenantIdAndCustomerId(String tenantId, String customerId);

    List<SegmentMembershipDocument> findByTenantIdAndSegmentId(String tenantId, String segmentId);

    Page<SegmentMembershipDocument> findByTenantIdAndSegmentId(String tenantId, String segmentId, Pageable pageable);

    long countByTenantIdAndSegmentId(String tenantId, String segmentId);

    void deleteByTenantIdAndSegmentId(String tenantId, String segmentId);

    void deleteByTenantIdAndSegmentIdAndCustomerId(String tenantId, String segmentId, String customerId);

    void deleteByTenantIdAndCustomerId(String tenantId, String customerId);
}
