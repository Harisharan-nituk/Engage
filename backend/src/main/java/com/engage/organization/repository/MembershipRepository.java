package com.engage.organization.repository;

import com.engage.organization.document.MembershipDocument;
import com.engage.organization.enums.MembershipStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MembershipRepository extends MongoRepository<MembershipDocument, String> {
    Optional<MembershipDocument> findByTenantIdAndUserId(String tenantId, String userId);

    List<MembershipDocument> findByUserIdAndStatus(String userId, MembershipStatus status);

    List<MembershipDocument> findByTenantIdOrderByCreatedAtAsc(String tenantId);

    long countByTenantIdAndRoleAndStatus(String tenantId, com.engage.organization.enums.Role role, MembershipStatus status);
}
