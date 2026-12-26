package com.engage.personalization.document;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("web_placements")
@CompoundIndex(name = "tenant_placement", def = "{'tenantId': 1, 'placementId': 1}", unique = true)
public class PlacementDocument {

    @Id
    private String id;
    private String tenantId;
    private String placementId;
    private String name;
    private String page;
    private String segmentId;
    private String body;
    private boolean enabled;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getPlacementId() { return placementId; }
    public void setPlacementId(String placementId) { this.placementId = placementId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPage() { return page; }
    public void setPage(String page) { this.page = page; }
    public String getSegmentId() { return segmentId; }
    public void setSegmentId(String segmentId) { this.segmentId = segmentId; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
