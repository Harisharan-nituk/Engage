package com.engage.campaign.document;

import com.engage.campaign.enums.AudienceBucket;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("campaign_audiences")
@CompoundIndex(name = "tenant_campaign_customer", def = "{'tenantId': 1, 'campaignId': 1, 'customerId': 1}", unique = true)
public class CampaignAudienceDocument {

    @Id
    private String id;
    private String tenantId;
    private String campaignId;
    private String customerId;
    private AudienceBucket bucket;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCampaignId() { return campaignId; }
    public void setCampaignId(String campaignId) { this.campaignId = campaignId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public AudienceBucket getBucket() { return bucket; }
    public void setBucket(AudienceBucket bucket) { this.bucket = bucket; }
}
