package com.engage.campaign.document;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.campaign.enums.CampaignKind;
import com.engage.campaign.enums.CampaignStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("campaigns")
@CompoundIndex(name = "tenant_campaign", def = "{'tenantId': 1, 'campaignId': 1}", unique = true)
@CompoundIndex(name = "tenant_status_updated", def = "{'tenantId': 1, 'status': 1, 'updatedAt': -1}")
@CompoundIndex(name = "tenant_segment", def = "{'tenantId': 1, 'segmentId': 1}")
public class CampaignDocument {

    @Id
    private String id;
    private String tenantId;
    private String campaignId;
    private String name;
    private CampaignChannel channel;
    private CampaignKind kind;
    private String triggerEventName;
    private Integer intervalHours;
    private Instant nextRunAt;
    private String conversionEventName;
    private Integer conversionWindowHours;
    private String variantBSubject;
    private String variantBBody;
    private int variantBPercent;
    private boolean optimizeSendTime;
    private String subscriptionGroupId;
    private String displayType;
    private String couponPoolId;
    private java.util.Map<String, String> localeSubjects;
    private java.util.Map<String, String> localeBodies;
    private Double geofenceLatitude;
    private Double geofenceLongitude;
    private Integer geofenceRadiusMeters;
    private String segmentId;
    private String segmentName;
    private String subject;
    private String body;
    private java.util.List<java.util.Map<String, String>> contentBlocks;
    private CampaignStatus status;
    private long audienceCount;
    private int holdoutPercent;
    private long holdoutCount;
    private boolean deliveryAttempted;
    private String createdByUserId;
    private String approvedByUserId;
    private Instant approvedAt;
    private Instant publishedAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCampaignId() { return campaignId; }
    public void setCampaignId(String campaignId) { this.campaignId = campaignId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public CampaignChannel getChannel() { return channel; }
    public void setChannel(CampaignChannel channel) { this.channel = channel; }
    public CampaignKind getKind() { return kind; }
    public void setKind(CampaignKind kind) { this.kind = kind; }
    public String getTriggerEventName() { return triggerEventName; }
    public void setTriggerEventName(String triggerEventName) { this.triggerEventName = triggerEventName; }
    public Integer getIntervalHours() { return intervalHours; }
    public void setIntervalHours(Integer intervalHours) { this.intervalHours = intervalHours; }
    public Instant getNextRunAt() { return nextRunAt; }
    public void setNextRunAt(Instant nextRunAt) { this.nextRunAt = nextRunAt; }
    public String getConversionEventName() { return conversionEventName; }
    public void setConversionEventName(String conversionEventName) { this.conversionEventName = conversionEventName; }
    public Integer getConversionWindowHours() { return conversionWindowHours; }
    public void setConversionWindowHours(Integer conversionWindowHours) { this.conversionWindowHours = conversionWindowHours; }
    public String getVariantBSubject() { return variantBSubject; }
    public void setVariantBSubject(String variantBSubject) { this.variantBSubject = variantBSubject; }
    public String getVariantBBody() { return variantBBody; }
    public void setVariantBBody(String variantBBody) { this.variantBBody = variantBBody; }
    public int getVariantBPercent() { return variantBPercent; }
    public void setVariantBPercent(int variantBPercent) { this.variantBPercent = variantBPercent; }
    public boolean isOptimizeSendTime() { return optimizeSendTime; }
    public void setOptimizeSendTime(boolean optimizeSendTime) { this.optimizeSendTime = optimizeSendTime; }
    public String getSubscriptionGroupId() { return subscriptionGroupId; }
    public void setSubscriptionGroupId(String subscriptionGroupId) { this.subscriptionGroupId = subscriptionGroupId; }
    public String getDisplayType() { return displayType; }
    public void setDisplayType(String displayType) { this.displayType = displayType; }
    public String getCouponPoolId() { return couponPoolId; }
    public void setCouponPoolId(String couponPoolId) { this.couponPoolId = couponPoolId; }
    public java.util.Map<String, String> getLocaleSubjects() { return localeSubjects; }
    public void setLocaleSubjects(java.util.Map<String, String> localeSubjects) { this.localeSubjects = localeSubjects; }
    public java.util.Map<String, String> getLocaleBodies() { return localeBodies; }
    public void setLocaleBodies(java.util.Map<String, String> localeBodies) { this.localeBodies = localeBodies; }
    public Double getGeofenceLatitude() { return geofenceLatitude; }
    public void setGeofenceLatitude(Double geofenceLatitude) { this.geofenceLatitude = geofenceLatitude; }
    public Double getGeofenceLongitude() { return geofenceLongitude; }
    public void setGeofenceLongitude(Double geofenceLongitude) { this.geofenceLongitude = geofenceLongitude; }
    public Integer getGeofenceRadiusMeters() { return geofenceRadiusMeters; }
    public void setGeofenceRadiusMeters(Integer geofenceRadiusMeters) { this.geofenceRadiusMeters = geofenceRadiusMeters; }
    public String getSegmentId() { return segmentId; }
    public void setSegmentId(String segmentId) { this.segmentId = segmentId; }
    public String getSegmentName() { return segmentName; }
    public void setSegmentName(String segmentName) { this.segmentName = segmentName; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public java.util.List<java.util.Map<String, String>> getContentBlocks() { return contentBlocks; }
    public void setContentBlocks(java.util.List<java.util.Map<String, String>> contentBlocks) { this.contentBlocks = contentBlocks; }
    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }
    public long getAudienceCount() { return audienceCount; }
    public void setAudienceCount(long audienceCount) { this.audienceCount = audienceCount; }
    public int getHoldoutPercent() { return holdoutPercent; }
    public void setHoldoutPercent(int holdoutPercent) { this.holdoutPercent = holdoutPercent; }
    public long getHoldoutCount() { return holdoutCount; }
    public void setHoldoutCount(long holdoutCount) { this.holdoutCount = holdoutCount; }
    public boolean isDeliveryAttempted() { return deliveryAttempted; }
    public void setDeliveryAttempted(boolean deliveryAttempted) { this.deliveryAttempted = deliveryAttempted; }
    public String getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(String createdByUserId) { this.createdByUserId = createdByUserId; }
    public String getApprovedByUserId() { return approvedByUserId; }
    public void setApprovedByUserId(String approvedByUserId) { this.approvedByUserId = approvedByUserId; }
    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
