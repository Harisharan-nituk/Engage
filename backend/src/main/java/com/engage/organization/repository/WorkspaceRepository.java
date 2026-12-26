package com.engage.organization.repository;

import com.engage.organization.document.WorkspaceDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface WorkspaceRepository extends MongoRepository<WorkspaceDocument, String> {
    List<WorkspaceDocument> findByTenantIdOrderByCreatedAtAsc(String tenantId);

    Optional<WorkspaceDocument> findByIdAndTenantId(String id, String tenantId);

    Optional<WorkspaceDocument> findByTenantIdAndDefaultWorkspaceTrue(String tenantId);

    boolean existsByTenantIdAndName(String tenantId, String name);
}
