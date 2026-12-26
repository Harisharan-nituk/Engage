package com.engage.organization.repository;

import com.engage.organization.document.InvitationDocument;
import com.engage.organization.enums.InvitationStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface InvitationRepository extends MongoRepository<InvitationDocument, String> {
    Optional<InvitationDocument> findByTokenHash(String tokenHash);

    List<InvitationDocument> findByTenantIdAndStatusOrderByCreatedAtDesc(String tenantId, InvitationStatus status);

    Optional<InvitationDocument> findByTenantIdAndEmailAndStatus(String tenantId, String email, InvitationStatus status);
}
