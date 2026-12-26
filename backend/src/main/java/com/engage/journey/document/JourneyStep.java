package com.engage.journey.document;

import com.engage.journey.enums.JourneyStepType;

public class JourneyStep {

    private JourneyStepType type;
    private Integer waitHours;
    private String campaignId;
    private String campaignName;
    private String eventName;

    public JourneyStepType getType() { return type; }
    public void setType(JourneyStepType type) { this.type = type; }
    public Integer getWaitHours() { return waitHours; }
    public void setWaitHours(Integer waitHours) { this.waitHours = waitHours; }
    public String getCampaignId() { return campaignId; }
    public void setCampaignId(String campaignId) { this.campaignId = campaignId; }
    public String getCampaignName() { return campaignName; }
    public void setCampaignName(String campaignName) { this.campaignName = campaignName; }
    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }
}
