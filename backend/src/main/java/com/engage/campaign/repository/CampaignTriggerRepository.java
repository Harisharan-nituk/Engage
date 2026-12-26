package com.engage.campaign.repository;

import com.engage.campaign.document.CampaignTriggerDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CampaignTriggerRepository extends MongoRepository<CampaignTriggerDocument, String> {
    Optional<CampaignTriggerDocument> findByTenantIdAndCampaignIdAndCustomerIdAndEventId(
            String tenantId, String campaignId, String customerId, String eventId);

    List<CampaignTriggerDocument> findByTenantIdAndCampaignIdOrderByCreatedAtDesc(String tenantId, String campaignId);
}
