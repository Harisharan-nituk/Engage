package com.engage.event.document;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

@Document("customer_events")
@CompoundIndex(name = "tenant_event", def = "{'tenantId': 1, 'eventId': 1}", unique = true)
@CompoundIndex(name = "tenant_customer_time", def = "{'tenantId': 1, 'customerId': 1, 'occurredAt': -1}")
@CompoundIndex(name = "tenant_name_time", def = "{'tenantId': 1, 'eventName': 1, 'occurredAt': -1}")
@CompoundIndex(name = "tenant_conflict", def = "{'tenantId': 1, 'conflictId': 1}")
public class CustomerEventDocument {

    @Id
    private String id;
    private String tenantId;
    private String eventId;
    private String customerId;
    private String anonymousId;
    private String eventName;
    private Instant occurredAt;
    private Map<String, Object> properties;
    private String source;
    private String platform;
    private String sessionId;
    private String conflictId;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getAnonymousId() { return anonymousId; }
    public void setAnonymousId(String anonymousId) { this.anonymousId = anonymousId; }
    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    public Map<String, Object> getProperties() { return properties; }
    public void setProperties(Map<String, Object> properties) { this.properties = properties; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getConflictId() { return conflictId; }
    public void setConflictId(String conflictId) { this.conflictId = conflictId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
