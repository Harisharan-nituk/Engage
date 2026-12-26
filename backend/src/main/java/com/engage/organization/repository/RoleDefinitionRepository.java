package com.engage.organization.repository;

import com.engage.organization.document.RoleDefinitionDocument;
import com.engage.organization.enums.Role;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface RoleDefinitionRepository extends MongoRepository<RoleDefinitionDocument, String> {
    Optional<RoleDefinitionDocument> findByTenantIdAndRole(String tenantId, Role role);

    List<RoleDefinitionDocument> findByTenantIdOrderByRoleAsc(String tenantId);
}
