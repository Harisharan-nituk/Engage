package com.engage.tracking.service;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.common.exception.ApiException;
import com.engage.consent.enums.ConsentStatus;
import com.engage.consent.service.ConsentService;
import com.engage.tracking.document.PreferenceTokenDocument;
import com.engage.tracking.repository.PreferenceTokenRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PreferenceService {

    private final PreferenceTokenRepository tokenRepository;
    private final ConsentService consentService;

    public PreferenceService(PreferenceTokenRepository tokenRepository, ConsentService consentService) {
        this.tokenRepository = tokenRepository;
        this.consentService = consentService;
    }

    public String issue(String tenantId, String customerId) {
        PreferenceTokenDocument token = new PreferenceTokenDocument();
        token.setToken(UUID.randomUUID().toString().replace("-", ""));
        token.setTenantId(tenantId);
        token.setCustomerId(customerId);
        tokenRepository.save(token);
        return token.getToken();
    }

    public Map<String, Object> load(String token) {
        PreferenceTokenDocument stored = require(token);
        List<Map<String, Object>> channels = new ArrayList<>();
        for (CampaignChannel channel : CampaignChannel.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("channel", channel.name());
            row.put("optedOut", consentService.isOptedOut(stored.getTenantId(), stored.getCustomerId(), channel));
            channels.add(row);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("customerId", stored.getCustomerId());
        data.put("channels", channels);
        return data;
    }

    public Map<String, Object> update(String token, String channelName, String status) {
        PreferenceTokenDocument stored = require(token);
        CampaignChannel channel;
        try {
            channel = CampaignChannel.valueOf(channelName);
        } catch (Exception ignored) {
            throw ApiException.badRequest("Unknown channel");
        }
        if ("OPTED_OUT".equals(status)) {
            consentService.optOut(stored.getTenantId(), stored.getCustomerId(), channel);
        } else if ("OPTED_IN".equals(status)) {
            consentService.optIn(stored.getTenantId(), stored.getCustomerId(), channel);
        } else {
            throw ApiException.badRequest("Status must be OPTED_IN or OPTED_OUT");
        }
        return load(token);
    }

    private PreferenceTokenDocument require(String token) {
        return tokenRepository.findByToken(token)
                .orElseThrow(() -> ApiException.notFound("Preference token not found"));
    }
}
