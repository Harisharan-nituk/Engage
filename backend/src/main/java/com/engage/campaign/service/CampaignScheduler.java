package com.engage.campaign.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CampaignScheduler {

    private final CampaignService campaignService;

    public CampaignScheduler(CampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @Scheduled(fixedDelay = 60000)
    public void run() {
        campaignService.runDuePeriodicCampaigns();
        campaignService.flushQueuedDeliveries();
    }
}
