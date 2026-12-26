package com.engage.segment.document;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("segment_memberships")
@CompoundIndex(name = "tenant_segment_customer", def = "{'tenantId': 1, 'segmentId': 1, 'customerId': 1}", unique = true)
@CompoundIndex(name = "tenant_customer", def = "{'tenantId': 1, 'customerId': 1}")
public class SegmentMembershipDocument {

    @Id
    private String id;
    private String tenantId;
    private String segmentId;
    private String segmentName;
    private String customerId;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getSegmentId() { return segmentId; }
    public void setSegmentId(String segmentId) { this.segmentId = segmentId; }
    public String getSegmentName() { return segmentName; }
    public void setSegmentName(String segmentName) { this.segmentName = segmentName; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
