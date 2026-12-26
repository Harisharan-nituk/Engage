package com.engage.organization.document;

import com.engage.organization.enums.OrganizationStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("organizations")
public class OrganizationDocument {

    @Id
    private String id;

    private String tenantId;
    private String name;

    @Indexed(unique = true)
    private String slug;

    private OrganizationStatus status;
    private boolean campaignApprovalRequired;
    private int maxMessagesPerCustomerPerDay;
    private boolean quietHoursEnabled;
    private int quietHoursStartHour;
    private int quietHoursEndHour;
    private String timezone;
    private java.util.List<String> allowedIps;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public OrganizationStatus getStatus() {
        return status;
    }

    public void setStatus(OrganizationStatus status) {
        this.status = status;
    }

    public boolean isCampaignApprovalRequired() {
        return campaignApprovalRequired;
    }

    public void setCampaignApprovalRequired(boolean campaignApprovalRequired) {
        this.campaignApprovalRequired = campaignApprovalRequired;
    }

    public int getMaxMessagesPerCustomerPerDay() {
        return maxMessagesPerCustomerPerDay;
    }

    public void setMaxMessagesPerCustomerPerDay(int maxMessagesPerCustomerPerDay) {
        this.maxMessagesPerCustomerPerDay = maxMessagesPerCustomerPerDay;
    }

    public boolean isQuietHoursEnabled() {
        return quietHoursEnabled;
    }

    public void setQuietHoursEnabled(boolean quietHoursEnabled) {
        this.quietHoursEnabled = quietHoursEnabled;
    }

    public int getQuietHoursStartHour() {
        return quietHoursStartHour;
    }

    public void setQuietHoursStartHour(int quietHoursStartHour) {
        this.quietHoursStartHour = quietHoursStartHour;
    }

    public int getQuietHoursEndHour() {
        return quietHoursEndHour;
    }

    public void setQuietHoursEndHour(int quietHoursEndHour) {
        this.quietHoursEndHour = quietHoursEndHour;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public java.util.List<String> getAllowedIps() {
        return allowedIps;
    }

    public void setAllowedIps(java.util.List<String> allowedIps) {
        this.allowedIps = allowedIps;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
