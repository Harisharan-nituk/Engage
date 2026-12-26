package com.engage.journey.document;

import com.engage.journey.enums.JourneyStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document("journeys")
@CompoundIndex(name = "tenant_journey", def = "{'tenantId': 1, 'journeyId': 1}", unique = true)
@CompoundIndex(name = "tenant_status_updated", def = "{'tenantId': 1, 'status': 1, 'updatedAt': -1}")
@CompoundIndex(name = "tenant_segment", def = "{'tenantId': 1, 'segmentId': 1}")
public class JourneyDocument {

    @Id
    private String id;
    private String tenantId;
    private String journeyId;
    private String name;
    private String segmentId;
    private String segmentName;
    private JourneyStatus status;
    private List<JourneyStep> steps = new ArrayList<>();
    private boolean executionAttempted;
    private String createdByUserId;
    private Instant publishedAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getJourneyId() { return journeyId; }
    public void setJourneyId(String journeyId) { this.journeyId = journeyId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSegmentId() { return segmentId; }
    public void setSegmentId(String segmentId) { this.segmentId = segmentId; }
    public String getSegmentName() { return segmentName; }
    public void setSegmentName(String segmentName) { this.segmentName = segmentName; }
    public JourneyStatus getStatus() { return status; }
    public void setStatus(JourneyStatus status) { this.status = status; }
    public List<JourneyStep> getSteps() { return steps; }
    public void setSteps(List<JourneyStep> steps) { this.steps = steps; }
    public boolean isExecutionAttempted() { return executionAttempted; }
    public void setExecutionAttempted(boolean executionAttempted) { this.executionAttempted = executionAttempted; }
    public String getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(String createdByUserId) { this.createdByUserId = createdByUserId; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
