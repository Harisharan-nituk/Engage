package com.engage.transactional.document;

import com.engage.campaign.enums.CampaignChannel;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("transactional_triggers")
@CompoundIndex(name = "tenant_message_event", def = "{'tenantId': 1, 'messageId': 1, 'eventId': 1}", unique = true)
@CompoundIndex(name = "tenant_customer_created", def = "{'tenantId': 1, 'customerId': 1, 'createdAt': -1}")
public class TransactionalTriggerDocument {

    @Id
    private String id;
    private String tenantId;
    private String triggerId;
    private String messageId;
    private String messageName;
    private String customerId;
    private String eventId;
    private String eventName;
    private CampaignChannel channel;
    private boolean deliveryAttempted;
    private boolean skippedDueToConsent;
    private boolean skippedDueToFrequencyCap;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getTriggerId() { return triggerId; }
    public void setTriggerId(String triggerId) { this.triggerId = triggerId; }
    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }
    public String getMessageName() { return messageName; }
    public void setMessageName(String messageName) { this.messageName = messageName; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }
    public CampaignChannel getChannel() { return channel; }
    public void setChannel(CampaignChannel channel) { this.channel = channel; }
    public boolean isDeliveryAttempted() { return deliveryAttempted; }
    public void setDeliveryAttempted(boolean deliveryAttempted) { this.deliveryAttempted = deliveryAttempted; }
    public boolean isSkippedDueToConsent() { return skippedDueToConsent; }
    public void setSkippedDueToConsent(boolean skippedDueToConsent) { this.skippedDueToConsent = skippedDueToConsent; }
    public boolean isSkippedDueToFrequencyCap() { return skippedDueToFrequencyCap; }
    public void setSkippedDueToFrequencyCap(boolean skippedDueToFrequencyCap) { this.skippedDueToFrequencyCap = skippedDueToFrequencyCap; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
