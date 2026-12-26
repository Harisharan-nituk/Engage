package com.engage.tracking.document;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.tracking.enums.EngagementKind;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("message_engagements")
@CompoundIndex(name = "tenant_source", def = "{'tenantId': 1, 'sourceType': 1, 'sourceId': 1, 'kind': 1}")
@CompoundIndex(name = "tenant_delivery_kind", def = "{'tenantId': 1, 'deliveryId': 1, 'kind': 1}")
@CompoundIndex(name = "tenant_customer_created", def = "{'tenantId': 1, 'customerId': 1, 'createdAt': -1}")
public class MessageEngagementDocument {

    @Id
    private String id;
    private String engagementId;
    private String tenantId;
    private String deliveryId;
    private String customerId;
    private DeliverySourceType sourceType;
    private String sourceId;
    private CampaignChannel channel;
    private EngagementKind kind;
    private String destinationUrl;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEngagementId() { return engagementId; }
    public void setEngagementId(String engagementId) { this.engagementId = engagementId; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getDeliveryId() { return deliveryId; }
    public void setDeliveryId(String deliveryId) { this.deliveryId = deliveryId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public DeliverySourceType getSourceType() { return sourceType; }
    public void setSourceType(DeliverySourceType sourceType) { this.sourceType = sourceType; }
    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public CampaignChannel getChannel() { return channel; }
    public void setChannel(CampaignChannel channel) { this.channel = channel; }
    public EngagementKind getKind() { return kind; }
    public void setKind(EngagementKind kind) { this.kind = kind; }
    public String getDestinationUrl() { return destinationUrl; }
    public void setDestinationUrl(String destinationUrl) { this.destinationUrl = destinationUrl; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
