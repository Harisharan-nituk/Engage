package com.engage.channel.repository;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ChannelConfigRepository extends MongoRepository<ChannelConfigDocument, String> {
    Optional<ChannelConfigDocument> findByTenantIdAndChannel(String tenantId, ChannelType channel);

    List<ChannelConfigDocument> findByTenantId(String tenantId);

    long countByTenantIdAndConfiguredTrue(String tenantId);
}
