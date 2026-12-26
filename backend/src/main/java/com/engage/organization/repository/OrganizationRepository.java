package com.engage.organization.repository;

import com.engage.organization.document.OrganizationDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface OrganizationRepository extends MongoRepository<OrganizationDocument, String> {
    Optional<OrganizationDocument> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
