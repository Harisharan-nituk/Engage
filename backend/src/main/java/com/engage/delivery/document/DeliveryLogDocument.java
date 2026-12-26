package com.engage.delivery.document;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.enums.DeliveryStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("delivery_logs")
@CompoundIndex(name = "tenant_created", def = "{'tenantId': 1, 'createdAt': -1}")
@CompoundIndex(name = "tenant_source", def = "{'tenantId': 1, 'sourceType': 1, 'sourceId': 1}")
@CompoundIndex(name = "tenant_customer_created", def = "{'tenantId': 1, 'customerId': 1, 'createdAt': -1}")
public class DeliveryLogDocument {

    @Id
    private String id;
    private String tenantId;
    private String deliveryId;
    private DeliverySourceType sourceType;
    private String sourceId;
    private String customerId;
    private CampaignChannel channel;
    private DeliveryStatus status;
    private String destination;
    private String providerMessageId;
    private String error;
    private String renderedSubject;
    private String renderedBody;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getDeliveryId() { return deliveryId; }
    public void setDeliveryId(String deliveryId) { this.deliveryId = deliveryId; }
    public DeliverySourceType getSourceType() { return sourceType; }
    public void setSourceType(DeliverySourceType sourceType) { this.sourceType = sourceType; }
    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public CampaignChannel getChannel() { return channel; }
    public void setChannel(CampaignChannel channel) { this.channel = channel; }
    public DeliveryStatus getStatus() { return status; }
    public void setStatus(DeliveryStatus status) { this.status = status; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public String getProviderMessageId() { return providerMessageId; }
    public void setProviderMessageId(String providerMessageId) { this.providerMessageId = providerMessageId; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public String getRenderedSubject() { return renderedSubject; }
    public void setRenderedSubject(String renderedSubject) { this.renderedSubject = renderedSubject; }
    public String getRenderedBody() { return renderedBody; }
    public void setRenderedBody(String renderedBody) { this.renderedBody = renderedBody; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
