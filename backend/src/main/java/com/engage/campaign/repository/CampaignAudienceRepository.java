package com.engage.campaign.repository;

import com.engage.campaign.document.CampaignAudienceDocument;
import com.engage.campaign.enums.AudienceBucket;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CampaignAudienceRepository extends MongoRepository<CampaignAudienceDocument, String> {
    List<CampaignAudienceDocument> findByTenantIdAndCampaignId(String tenantId, String campaignId);

    long countByTenantIdAndCampaignIdAndBucket(String tenantId, String campaignId, AudienceBucket bucket);

    void deleteByTenantIdAndCampaignId(String tenantId, String campaignId);
}
