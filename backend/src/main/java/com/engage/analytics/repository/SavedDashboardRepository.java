package com.engage.analytics.repository;

import com.engage.analytics.document.SavedDashboardDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SavedDashboardRepository extends MongoRepository<SavedDashboardDocument, String> {
    List<SavedDashboardDocument> findByTenantIdOrderByUpdatedAtDesc(String tenantId);

    Optional<SavedDashboardDocument> findByTenantIdAndDashboardId(String tenantId, String dashboardId);
}
