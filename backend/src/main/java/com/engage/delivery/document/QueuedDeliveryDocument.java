package com.engage.delivery.document;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.delivery.enums.DeliverySourceType;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("queued_deliveries")
@CompoundIndex(name = "tenant_status_hour", def = "{'tenantId': 1, 'status': 1, 'preferredHourUtc': 1}")
public class QueuedDeliveryDocument {

    @Id
    private String id;
    private String tenantId;
    private String queueId;
    private String customerId;
    private CampaignChannel channel;
    private String subject;
    private String body;
    private DeliverySourceType sourceType;
    private String sourceId;
    private int preferredHourUtc;
    private String status;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getQueueId() { return queueId; }
    public void setQueueId(String queueId) { this.queueId = queueId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public CampaignChannel getChannel() { return channel; }
    public void setChannel(CampaignChannel channel) { this.channel = channel; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public DeliverySourceType getSourceType() { return sourceType; }
    public void setSourceType(DeliverySourceType sourceType) { this.sourceType = sourceType; }
    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public int getPreferredHourUtc() { return preferredHourUtc; }
    public void setPreferredHourUtc(int preferredHourUtc) { this.preferredHourUtc = preferredHourUtc; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
