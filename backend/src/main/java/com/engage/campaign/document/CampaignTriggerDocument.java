package com.engage.campaign.document;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("campaign_triggers")
@CompoundIndex(name = "tenant_campaign_customer_event", def = "{'tenantId': 1, 'campaignId': 1, 'customerId': 1, 'eventId': 1}", unique = true)
public class CampaignTriggerDocument {

    @Id
    private String id;
    private String tenantId;
    private String triggerId;
    private String campaignId;
    private String customerId;
    private String eventId;
    private String eventName;
    private boolean deliveryAttempted;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getTriggerId() { return triggerId; }
    public void setTriggerId(String triggerId) { this.triggerId = triggerId; }
    public String getCampaignId() { return campaignId; }
    public void setCampaignId(String campaignId) { this.campaignId = campaignId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }
    public boolean isDeliveryAttempted() { return deliveryAttempted; }
    public void setDeliveryAttempted(boolean deliveryAttempted) { this.deliveryAttempted = deliveryAttempted; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
