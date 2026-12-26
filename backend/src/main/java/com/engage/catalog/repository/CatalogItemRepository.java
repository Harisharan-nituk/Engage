package com.engage.catalog.repository;

import com.engage.catalog.document.CatalogItemDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CatalogItemRepository extends MongoRepository<CatalogItemDocument, String> {
    Optional<CatalogItemDocument> findByTenantIdAndItemId(String tenantId, String itemId);

    Optional<CatalogItemDocument> findByTenantIdAndSku(String tenantId, String sku);

    List<CatalogItemDocument> findByTenantIdOrderByUpdatedAtDesc(String tenantId);

    long countByTenantId(String tenantId);
}
