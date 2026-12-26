package com.engage.coupon.document;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document("coupon_pools")
@CompoundIndex(name = "tenant_pool", def = "{'tenantId': 1, 'poolId': 1}", unique = true)
public class CouponPoolDocument {

    @Id
    private String id;
    private String tenantId;
    private String poolId;
    private String name;
    private List<String> remainingCodes = new ArrayList<>();
    private List<String> assignedCodes = new ArrayList<>();

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getPoolId() { return poolId; }
    public void setPoolId(String poolId) { this.poolId = poolId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public List<String> getRemainingCodes() { return remainingCodes; }
    public void setRemainingCodes(List<String> remainingCodes) { this.remainingCodes = remainingCodes; }
    public List<String> getAssignedCodes() { return assignedCodes; }
    public void setAssignedCodes(List<String> assignedCodes) { this.assignedCodes = assignedCodes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
