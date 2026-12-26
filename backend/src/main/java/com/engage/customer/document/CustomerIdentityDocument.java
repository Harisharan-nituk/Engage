package com.engage.customer.document;

import com.engage.customer.enums.IdentityType;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("customer_identities")
@CompoundIndex(name = "tenant_type_value", def = "{'tenantId': 1, 'type': 1, 'value': 1}", unique = true)
@CompoundIndex(name = "tenant_customer", def = "{'tenantId': 1, 'customerId': 1}")
public class CustomerIdentityDocument {

    @Id
    private String id;
    private String tenantId;
    private String customerId;
    private IdentityType type;
    private String value;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public IdentityType getType() { return type; }
    public void setType(IdentityType type) { this.type = type; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
