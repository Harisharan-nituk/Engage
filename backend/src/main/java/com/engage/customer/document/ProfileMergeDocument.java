package com.engage.customer.document;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("profile_merges")
@CompoundIndex(name = "tenant_surviving", def = "{'tenantId': 1, 'survivingCustomerId': 1, 'createdAt': -1}")
public class ProfileMergeDocument {

    @Id
    private String id;
    private String tenantId;
    private String survivingCustomerId;
    private String mergedCustomerId;
    private String mergedByUserId;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getSurvivingCustomerId() { return survivingCustomerId; }
    public void setSurvivingCustomerId(String survivingCustomerId) { this.survivingCustomerId = survivingCustomerId; }
    public String getMergedCustomerId() { return mergedCustomerId; }
    public void setMergedCustomerId(String mergedCustomerId) { this.mergedCustomerId = mergedCustomerId; }
    public String getMergedByUserId() { return mergedByUserId; }
    public void setMergedByUserId(String mergedByUserId) { this.mergedByUserId = mergedByUserId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
