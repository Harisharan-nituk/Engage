package com.engage.suppression.repository;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.suppression.document.SuppressionDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SuppressionRepository extends MongoRepository<SuppressionDocument, String> {
    List<SuppressionDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<SuppressionDocument> findByTenantIdAndChannelAndDestination(String tenantId, CampaignChannel channel, String destination);
}
