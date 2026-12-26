package com.engage.export.repository;

import com.engage.export.document.DataExportDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface DataExportRepository extends MongoRepository<DataExportDocument, String> {
    List<DataExportDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<DataExportDocument> findByTenantIdAndExportId(String tenantId, String exportId);
}
