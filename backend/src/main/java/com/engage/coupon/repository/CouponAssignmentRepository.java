package com.engage.coupon.repository;

import com.engage.coupon.document.CouponAssignmentDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface CouponAssignmentRepository extends MongoRepository<CouponAssignmentDocument, String> {
    Optional<CouponAssignmentDocument> findByTenantIdAndPoolIdAndCustomerId(String tenantId, String poolId, String customerId);
}
