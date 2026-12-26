package com.engage.segment.document;

import com.engage.segment.enums.SegmentMatch;
import com.engage.segment.enums.SegmentStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document("segments")
@CompoundIndex(name = "tenant_segment", def = "{'tenantId': 1, 'segmentId': 1}", unique = true)
@CompoundIndex(name = "tenant_status_updated", def = "{'tenantId': 1, 'status': 1, 'updatedAt': -1}")
public class SegmentDocument {

    @Id
    private String id;
    private String tenantId;
    private String segmentId;
    private String name;
    private String description;
    private SegmentStatus status;
    private SegmentMatch match;
    private List<SegmentRule> rules = new ArrayList<>();
    private long memberCount;
    private Instant lastEvaluatedAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getSegmentId() { return segmentId; }
    public void setSegmentId(String segmentId) { this.segmentId = segmentId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public SegmentStatus getStatus() { return status; }
    public void setStatus(SegmentStatus status) { this.status = status; }
    public SegmentMatch getMatch() { return match; }
    public void setMatch(SegmentMatch match) { this.match = match; }
    public List<SegmentRule> getRules() { return rules; }
    public void setRules(List<SegmentRule> rules) { this.rules = rules; }
    public long getMemberCount() { return memberCount; }
    public void setMemberCount(long memberCount) { this.memberCount = memberCount; }
    public Instant getLastEvaluatedAt() { return lastEvaluatedAt; }
    public void setLastEvaluatedAt(Instant lastEvaluatedAt) { this.lastEvaluatedAt = lastEvaluatedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
