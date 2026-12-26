package com.engage.coupon.repository;

import com.engage.coupon.document.CouponPoolDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CouponPoolRepository extends MongoRepository<CouponPoolDocument, String> {
    List<CouponPoolDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<CouponPoolDocument> findByTenantIdAndPoolId(String tenantId, String poolId);
}
