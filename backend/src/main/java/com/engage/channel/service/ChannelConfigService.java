package com.engage.channel.service;

import com.engage.audit.service.AuditService;
import com.engage.campaign.enums.CampaignChannel;
import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.dto.ChannelConfigResponse;
import com.engage.channel.dto.ChannelOverviewResponse;
import com.engage.channel.dto.SaveChannelConfigRequest;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.channel.repository.ChannelConfigRepository;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ChannelConfigService {

    private static final Map<ChannelType, Set<ChannelProvider>> ALLOWED_PROVIDERS = Map.of(
            ChannelType.EMAIL, EnumSet.of(ChannelProvider.SMTP, ChannelProvider.SENDGRID),
            ChannelType.SMS, EnumSet.of(ChannelProvider.TWILIO),
            ChannelType.PUSH, EnumSet.of(ChannelProvider.FCM, ChannelProvider.APNS),
            ChannelType.WHATSAPP, EnumSet.of(ChannelProvider.META),
            ChannelType.IN_APP, EnumSet.of(ChannelProvider.INTERNAL),
            ChannelType.WEB_PUSH, EnumSet.of(ChannelProvider.VAPID),
            ChannelType.CARDS, EnumSet.of(ChannelProvider.INTERNAL),
            ChannelType.ON_SITE, EnumSet.of(ChannelProvider.INTERNAL),
            ChannelType.RCS, EnumSet.of(ChannelProvider.TWILIO)
    );

    private final ChannelConfigRepository channelConfigRepository;
    private final SecretEncryptor secretEncryptor;
    private final AuditService auditService;

    public ChannelConfigService(
            ChannelConfigRepository channelConfigRepository,
            SecretEncryptor secretEncryptor,
            AuditService auditService
    ) {
        this.channelConfigRepository = channelConfigRepository;
        this.secretEncryptor = secretEncryptor;
        this.auditService = auditService;
    }

    public List<ChannelConfigResponse> list() {
        String tenantId = TenantContext.requireTenantId();
        return Arrays.stream(ChannelType.values())
                .map(channel -> channelConfigRepository.findByTenantIdAndChannel(tenantId, channel)
                        .map(this::toResponse)
                        .orElseGet(() -> empty(channel)))
                .toList();
    }

    public ChannelOverviewResponse overview() {
        String tenantId = TenantContext.requireTenantId();
        long ready = channelConfigRepository.findByTenantId(tenantId).stream()
                .filter(this::deliveryReady)
                .count();
        return new ChannelOverviewResponse(
                channelConfigRepository.countByTenantIdAndConfiguredTrue(tenantId),
                ready
        );
    }

    public ChannelConfigResponse get(ChannelType channel) {
        return channelConfigRepository.findByTenantIdAndChannel(TenantContext.requireTenantId(), channel)
                .map(this::toResponse)
                .orElseGet(() -> empty(channel));
    }

    public ChannelConfigResponse save(ChannelType channel, SaveChannelConfigRequest request) {
        String tenantId = TenantContext.requireTenantId();
        if (!ALLOWED_PROVIDERS.get(channel).contains(request.provider())) {
            throw ApiException.badRequest("That provider is not supported for " + channel.name());
        }
        ChannelConfigDocument config = channelConfigRepository.findByTenantIdAndChannel(tenantId, channel)
                .orElseGet(ChannelConfigDocument::new);
        String credential = blankToNull(request.credential());
        boolean credentialPresent = credential != null || hasCredential(config);
        validate(channel, request, credentialPresent);
        config.setTenantId(tenantId);
        config.setChannel(channel);
        config.setProvider(request.provider());
        config.setSenderIdentity(blankToNull(request.senderIdentity()));
        config.setEndpoint(blankToNull(request.endpoint()));
        if (credential != null) {
            config.setEncryptedCredential(secretEncryptor.encrypt(credential));
        }
        config.setEnabled(request.enabled());
        config.setConfigured(true);
        config = channelConfigRepository.save(config);
        auditService.recordCurrent("CHANNEL_CONFIGURED", "channel", channel.name(), Map.of(
                "provider", request.provider().name(),
                "enabled", request.enabled(),
                "deliveryReady", deliveryReady(config)
        ));
        return toResponse(config);
    }

    public boolean isConfigured(String tenantId, CampaignChannel campaignChannel) {
        ChannelType channel = ChannelType.valueOf(campaignChannel.name());
        return channelConfigRepository.findByTenantIdAndChannel(tenantId, channel)
                .map(ChannelConfigDocument::isConfigured)
                .orElse(false);
    }

    public boolean isDeliveryReady(String tenantId, CampaignChannel campaignChannel) {
        ChannelType channel = ChannelType.valueOf(campaignChannel.name());
        return channelConfigRepository.findByTenantIdAndChannel(tenantId, channel)
                .map(this::deliveryReady)
                .orElse(false);
    }

    private void validate(ChannelType channel, SaveChannelConfigRequest request, boolean credentialPresent) {
        if (channel == ChannelType.EMAIL && request.provider() == ChannelProvider.SMTP && blankToNull(request.endpoint()) == null) {
            throw ApiException.badRequest("SMTP email configuration requires a host");
        }
        if ((channel == ChannelType.SMS || channel == ChannelType.RCS) && blankToNull(request.endpoint()) == null) {
            throw ApiException.badRequest(channel.name() + " configuration requires a Twilio account SID");
        }
        if (channel == ChannelType.PUSH && request.provider() == ChannelProvider.APNS && blankToNull(request.endpoint()) == null) {
            throw ApiException.badRequest("APNS configuration requires teamId:keyId");
        }
        if ((channel == ChannelType.EMAIL || channel == ChannelType.SMS || channel == ChannelType.WHATSAPP || channel == ChannelType.RCS)
                && blankToNull(request.senderIdentity()) == null) {
            throw ApiException.badRequest(channel.name() + " configuration requires a sender identity");
        }
        if (!internalChannel(channel) && !credentialPresent) {
            throw ApiException.badRequest(channel.name() + " configuration requires a credential");
        }
    }

    private ChannelConfigResponse toResponse(ChannelConfigDocument config) {
        return new ChannelConfigResponse(
                config.getChannel(),
                config.getProvider(),
                config.getSenderIdentity(),
                config.getEndpoint(),
                config.isEnabled(),
                config.isConfigured(),
                hasCredential(config),
                true,
                deliveryReady(config),
                config.getUpdatedAt()
        );
    }

    private boolean deliveryReady(ChannelConfigDocument config) {
        if (!config.isConfigured() || !config.isEnabled() || config.getProvider() == null) {
            return false;
        }
        if (!internalChannel(config.getChannel()) && !hasCredential(config)) {
            return false;
        }
        if (config.getChannel() == ChannelType.EMAIL && config.getProvider() == ChannelProvider.SMTP
                && (config.getEndpoint() == null || config.getEndpoint().isBlank())) {
            return false;
        }
        if ((config.getChannel() == ChannelType.SMS || config.getChannel() == ChannelType.RCS)
                && (config.getEndpoint() == null || config.getEndpoint().isBlank())) {
            return false;
        }
        return true;
    }

    private ChannelConfigResponse empty(ChannelType channel) {
        return new ChannelConfigResponse(channel, null, null, null, false, false, false, false, false, null);
    }

    private boolean internalChannel(ChannelType channel) {
        return channel == ChannelType.IN_APP || channel == ChannelType.CARDS || channel == ChannelType.ON_SITE;
    }

    private boolean hasCredential(ChannelConfigDocument config) {
        return config.getEncryptedCredential() != null && !config.getEncryptedCredential().isBlank();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
