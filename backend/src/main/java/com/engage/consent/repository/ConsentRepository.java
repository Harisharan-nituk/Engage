package com.engage.consent.repository;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.consent.document.ConsentDocument;
import com.engage.consent.enums.ConsentStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ConsentRepository extends MongoRepository<ConsentDocument, String> {
    Optional<ConsentDocument> findByTenantIdAndCustomerIdAndChannel(String tenantId, String customerId, CampaignChannel channel);

    List<ConsentDocument> findByTenantIdAndCustomerId(String tenantId, String customerId);

    List<ConsentDocument> findByTenantIdOrderByUpdatedAtDesc(String tenantId);

    long countByTenantIdAndStatus(String tenantId, ConsentStatus status);
}
