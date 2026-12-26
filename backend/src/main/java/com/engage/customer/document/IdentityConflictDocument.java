package com.engage.customer.document;

import com.engage.customer.enums.ConflictStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Document("identity_conflicts")
@CompoundIndex(name = "tenant_status_created", def = "{'tenantId': 1, 'status': 1, 'createdAt': -1}")
public class IdentityConflictDocument {

    @Id
    private String id;
    private String tenantId;
    private List<String> customerIds = new ArrayList<>();
    private Map<String, String> incomingIdentities;
    private ConflictStatus status;
    private String resolvedByUserId;
    private Instant resolvedAt;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public List<String> getCustomerIds() { return customerIds; }
    public void setCustomerIds(List<String> customerIds) { this.customerIds = customerIds; }
    public Map<String, String> getIncomingIdentities() { return incomingIdentities; }
    public void setIncomingIdentities(Map<String, String> incomingIdentities) { this.incomingIdentities = incomingIdentities; }
    public ConflictStatus getStatus() { return status; }
    public void setStatus(ConflictStatus status) { this.status = status; }
    public String getResolvedByUserId() { return resolvedByUserId; }
    public void setResolvedByUserId(String resolvedByUserId) { this.resolvedByUserId = resolvedByUserId; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
