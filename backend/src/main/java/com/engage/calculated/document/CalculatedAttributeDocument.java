package com.engage.calculated.document;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("calculated_attributes")
@CompoundIndex(name = "tenant_key", def = "{'tenantId': 1, 'key': 1}", unique = true)
public class CalculatedAttributeDocument {

    @Id
    private String id;
    private String tenantId;
    private String key;
    private String label;
    private String eventName;
    private String aggregation;
    private String property;
    private Instant lastComputedAt;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }
    public String getAggregation() { return aggregation; }
    public void setAggregation(String aggregation) { this.aggregation = aggregation; }
    public String getProperty() { return property; }
    public void setProperty(String property) { this.property = property; }
    public Instant getLastComputedAt() { return lastComputedAt; }
    public void setLastComputedAt(Instant lastComputedAt) { this.lastComputedAt = lastComputedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
