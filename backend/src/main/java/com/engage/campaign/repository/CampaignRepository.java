package com.engage.campaign.repository;

import com.engage.campaign.document.CampaignDocument;
import com.engage.campaign.enums.CampaignStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CampaignRepository extends MongoRepository<CampaignDocument, String> {
    Optional<CampaignDocument> findByTenantIdAndCampaignId(String tenantId, String campaignId);

    List<CampaignDocument> findByTenantIdOrderByUpdatedAtDesc(String tenantId);

    List<CampaignDocument> findByTenantIdAndSegmentIdAndStatus(String tenantId, String segmentId, CampaignStatus status);

    List<CampaignDocument> findByStatus(CampaignStatus status);

    long countByTenantId(String tenantId);

    long countByTenantIdAndStatus(String tenantId, CampaignStatus status);
}
