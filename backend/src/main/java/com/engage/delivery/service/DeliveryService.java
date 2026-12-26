package com.engage.delivery.service;

import com.engage.campaign.document.CampaignDocument;
import com.engage.campaign.enums.CampaignChannel;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelType;
import com.engage.channel.repository.ChannelConfigRepository;
import com.engage.channel.service.ChannelConfigService;
import com.engage.channel.service.SecretEncryptor;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.consent.service.ConsentService;
import com.engage.coupon.service.CouponService;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.delivery.adapter.ChannelAdapter;
import com.engage.delivery.document.CardMessageDocument;
import com.engage.delivery.document.DeliveryLogDocument;
import com.engage.delivery.document.InAppMessageDocument;
import com.engage.delivery.document.OnSiteMessageDocument;
import com.engage.delivery.dto.DeliveryLogResponse;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.dto.InAppMessageResponse;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.enums.DeliveryStatus;
import com.engage.delivery.repository.CardMessageRepository;
import com.engage.delivery.repository.DeliveryLogRepository;
import com.engage.delivery.repository.InAppMessageRepository;
import com.engage.delivery.repository.OnSiteMessageRepository;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.organization.document.OrganizationDocument;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.personalization.service.PersonalizationService;
import com.engage.suppression.service.SuppressionService;
import com.engage.tracking.service.TrackingService;
import com.engage.webhook.service.WebhookService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DeliveryService {

    private final ChannelConfigRepository channelConfigRepository;
    private final ChannelConfigService channelConfigService;
    private final SecretEncryptor secretEncryptor;
    private final CustomerProfileRepository profileRepository;
    private final ConsentService consentService;
    private final OrganizationRepository organizationRepository;
    private final PersonalizationService personalizationService;
    private final DeliveryLogRepository deliveryLogRepository;
    private final InAppMessageRepository inAppMessageRepository;
    private final CardMessageRepository cardMessageRepository;
    private final OnSiteMessageRepository onSiteMessageRepository;
    private final TrackingService trackingService;
    private final WebhookService webhookService;
    private final CustomerEventRepository eventRepository;
    private final SuppressionService suppressionService;
    private final CampaignRepository campaignRepository;
    private final CouponService couponService;
    private final Map<String, ChannelAdapter> adapters;

    public DeliveryService(
            ChannelConfigRepository channelConfigRepository,
            ChannelConfigService channelConfigService,
            SecretEncryptor secretEncryptor,
            CustomerProfileRepository profileRepository,
            ConsentService consentService,
            OrganizationRepository organizationRepository,
            PersonalizationService personalizationService,
            DeliveryLogRepository deliveryLogRepository,
            InAppMessageRepository inAppMessageRepository,
            CardMessageRepository cardMessageRepository,
            OnSiteMessageRepository onSiteMessageRepository,
            TrackingService trackingService,
            WebhookService webhookService,
            CustomerEventRepository eventRepository,
            SuppressionService suppressionService,
            CampaignRepository campaignRepository,
            CouponService couponService,
            List<ChannelAdapter> adapters
    ) {
        this.channelConfigRepository = channelConfigRepository;
        this.channelConfigService = channelConfigService;
        this.secretEncryptor = secretEncryptor;
        this.profileRepository = profileRepository;
        this.consentService = consentService;
        this.organizationRepository = organizationRepository;
        this.personalizationService = personalizationService;
        this.deliveryLogRepository = deliveryLogRepository;
        this.inAppMessageRepository = inAppMessageRepository;
        this.cardMessageRepository = cardMessageRepository;
        this.onSiteMessageRepository = onSiteMessageRepository;
        this.trackingService = trackingService;
        this.webhookService = webhookService;
        this.eventRepository = eventRepository;
        this.suppressionService = suppressionService;
        this.campaignRepository = campaignRepository;
        this.couponService = couponService;
        this.adapters = adapters.stream().collect(Collectors.toMap(
                adapter -> adapter.channel().name() + ":" + adapter.provider().name(),
                Function.identity()
        ));
    }

    public boolean isReady(String tenantId, CampaignChannel channel) {
        return channelConfigService.isDeliveryReady(tenantId, channel);
    }

    public DeliveryResult deliverToCustomer(
            String tenantId,
            String customerId,
            CampaignChannel channel,
            String subject,
            String body,
            DeliverySourceType sourceType,
            String sourceId
    ) {
        if (!isReady(tenantId, channel)) {
            return DeliveryResult.skipped("Channel is not ready to send");
        }
        if (consentService.isOptedOut(tenantId, customerId, channel)) {
            return save(tenantId, customerId, channel, sourceType, sourceId, DeliveryResult.skipped("Customer opted out"), subject, body, nextDeliveryId());
        }
        if (frequencyCapped(tenantId, customerId)) {
            return save(tenantId, customerId, channel, sourceType, sourceId, DeliveryResult.skipped("Frequency cap reached"), subject, body, nextDeliveryId());
        }
        if (quietHours(tenantId, sourceType)) {
            return save(tenantId, customerId, channel, sourceType, sourceId, DeliveryResult.skipped("Quiet hours"), subject, body, nextDeliveryId());
        }
        CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .filter(item -> item.getStatus() == ProfileStatus.ACTIVE)
                .orElse(null);
        if (profile == null) {
            return save(tenantId, customerId, channel, sourceType, sourceId, DeliveryResult.failed(null, "Customer not found"), subject, body, nextDeliveryId());
        }
        String destination = destination(channel, profile);
        if (suppressionService.isSuppressed(tenantId, channel, destination)) {
            return save(tenantId, customerId, channel, sourceType, sourceId, DeliveryResult.skipped("Destination is suppressed"), subject, body, nextDeliveryId());
        }
        Map<String, String> extra = new HashMap<>();
        CampaignDocument campaign = sourceType == DeliverySourceType.CAMPAIGN && sourceId != null
                ? campaignRepository.findByTenantIdAndCampaignId(tenantId, sourceId).orElse(null)
                : null;
        if (campaign != null && campaign.getCouponPoolId() != null) {
            String code = couponService.assign(tenantId, campaign.getCouponPoolId(), customerId, campaign.getCampaignId());
            if (code == null) {
                return save(tenantId, customerId, channel, sourceType, sourceId, DeliveryResult.skipped("No coupon codes remaining"), subject, body, nextDeliveryId());
            }
            extra.put("coupon", code);
        }
        PersonalizationService.RenderedMessage rendered = personalizationService.renderForCustomer(tenantId, customerId, subject, body, extra);
        String deliveryId = nextDeliveryId();
        TrackingService.PreparedMessage prepared = trackingService.prepare(
                tenantId, customerId, deliveryId, channel, sourceType, sourceId, rendered.subject(), rendered.body());
        ChannelConfigDocument config = channelConfigRepository
                .findByTenantIdAndChannel(tenantId, ChannelType.valueOf(channel.name()))
                .orElse(null);
        ChannelAdapter adapter = config == null ? null : adapters.get(config.getChannel().name() + ":" + config.getProvider().name());
        DeliveryResult result;
        if (config == null || adapter == null) {
            result = DeliveryResult.failed(destination, "No adapter is registered for this channel");
        } else {
            String credential = config.getEncryptedCredential() == null ? null : secretEncryptor.decrypt(config.getEncryptedCredential());
            result = adapter.send(config, credential, profile, destination, prepared.subject(), prepared.body(), sourceId);
        }
        DeliveryResult saved = save(tenantId, customerId, channel, sourceType, sourceId, result, prepared.subject(), prepared.body(), deliveryId);
        if (saved.status() == DeliveryStatus.SENT && channel == CampaignChannel.IN_APP && campaign != null && campaign.getDisplayType() != null
                && saved.providerMessageId() != null) {
            inAppMessageRepository.findByTenantIdAndMessageId(tenantId, saved.providerMessageId()).ifPresent(message -> {
                message.setDisplayType(campaign.getDisplayType());
                inAppMessageRepository.save(message);
            });
        }
        if (saved.status() == DeliveryStatus.SENT) {
            webhookService.dispatch(tenantId, "message.sent", Map.of(
                    "deliveryId", deliveryId,
                    "customerId", customerId,
                    "sourceId", sourceId == null ? "" : sourceId,
                    "channel", channel.name()
            ));
        }
        return saved;
    }

    public DeliveryResult deliverToAddress(
            String tenantId,
            CampaignChannel channel,
            String destination,
            String subject,
            String body,
            DeliverySourceType sourceType,
            String sourceId
    ) {
        if (!isReady(tenantId, channel)) {
            return DeliveryResult.skipped("Channel is not ready to send");
        }
        if (suppressionService.isSuppressed(tenantId, channel, destination)) {
            return save(tenantId, null, channel, sourceType, sourceId, DeliveryResult.skipped("Destination is suppressed"), subject, body, nextDeliveryId());
        }
        ChannelConfigDocument config = channelConfigRepository
                .findByTenantIdAndChannel(tenantId, ChannelType.valueOf(channel.name()))
                .orElse(null);
        ChannelAdapter adapter = config == null ? null : adapters.get(config.getChannel().name() + ":" + config.getProvider().name());
        DeliveryResult result;
        if (config == null || adapter == null) {
            result = DeliveryResult.failed(destination, "No adapter is registered for this channel");
        } else {
            String credential = config.getEncryptedCredential() == null ? null : secretEncryptor.decrypt(config.getEncryptedCredential());
            CustomerProfileDocument profile = new CustomerProfileDocument();
            profile.setTenantId(tenantId);
            profile.setEmail(destination);
            result = adapter.send(config, credential, profile, destination, subject, body, sourceId);
        }
        return save(tenantId, null, channel, sourceType, sourceId, result, subject, body, nextDeliveryId());
    }

    public List<DeliveryLogResponse> list(DeliverySourceType sourceType, String sourceId, String customerId) {
        String tenantId = TenantContext.requireTenantId();
        List<DeliveryLogDocument> logs;
        if (sourceType != null && sourceId != null) {
            logs = deliveryLogRepository.findByTenantIdAndSourceTypeAndSourceIdOrderByCreatedAtDesc(tenantId, sourceType, sourceId);
        } else if (customerId != null) {
            logs = deliveryLogRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId);
        } else {
            logs = deliveryLogRepository.findByTenantIdOrderByCreatedAtDesc(tenantId);
        }
        return logs.stream().map(this::toLog).toList();
    }

    public List<InAppMessageResponse> inbox(String customerId) {
        String tenantId = TenantContext.requireTenantId();
        List<InAppMessageDocument> messages = customerId == null || customerId.isBlank()
                ? inAppMessageRepository.findByTenantIdOrderByCreatedAtDesc(tenantId)
                : inAppMessageRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId);
        return messages.stream().map(this::toInbox).toList();
    }

    public InAppMessageResponse markInboxRead(String messageId) {
        String tenantId = TenantContext.requireTenantId();
        InAppMessageDocument message = inAppMessageRepository.findByTenantIdAndMessageId(tenantId, messageId)
                .orElseThrow(() -> ApiException.notFound("Inbox message not found"));
        message.setRead(true);
        inAppMessageRepository.save(message);
        deliveryLogRepository.findByTenantIdAndProviderMessageId(tenantId, messageId).ifPresent(trackingService::recordInboxOpen);
        return toInbox(message);
    }

    public List<InAppMessageResponse> cards(String customerId) {
        String tenantId = TenantContext.requireTenantId();
        List<CardMessageDocument> messages = customerId == null || customerId.isBlank()
                ? cardMessageRepository.findByTenantIdOrderByCreatedAtDesc(tenantId)
                : cardMessageRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId);
        return messages.stream().map(item -> new InAppMessageResponse(
                item.getMessageId(), item.getCustomerId(), item.getSourceId(), item.getTitle(), item.getBody(), item.isDismissed(), "CARD", item.getCreatedAt()
        )).toList();
    }

    public List<InAppMessageResponse> onsite(String customerId) {
        String tenantId = TenantContext.requireTenantId();
        List<OnSiteMessageDocument> messages = customerId == null || customerId.isBlank()
                ? onSiteMessageRepository.findByTenantIdOrderByCreatedAtDesc(tenantId)
                : onSiteMessageRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(tenantId, customerId);
        return messages.stream().map(item -> new InAppMessageResponse(
                item.getMessageId(), item.getCustomerId(), item.getSourceId(), item.getTitle(), item.getBody(), item.isDismissed(), "ON_SITE", item.getCreatedAt()
        )).toList();
    }

    public int preferredHourUtc(String tenantId, String customerId) {
        Map<Integer, Integer> hours = new HashMap<>();
        for (CustomerEventDocument event : eventRepository.findByTenantIdAndCustomerId(tenantId, customerId)) {
            if (event.getOccurredAt() == null) {
                continue;
            }
            int hour = event.getOccurredAt().atZone(ZoneOffset.UTC).getHour();
            hours.merge(hour, 1, Integer::sum);
        }
        return hours.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(Instant.now().atZone(ZoneOffset.UTC).getHour());
    }

    private boolean frequencyCapped(String tenantId, String customerId) {
        int cap = organizationRepository.findById(tenantId)
                .map(OrganizationDocument::getMaxMessagesPerCustomerPerDay)
                .orElse(0);
        if (cap <= 0) {
            return false;
        }
        Instant dayStart = Instant.now().truncatedTo(ChronoUnit.DAYS);
        return deliveryLogRepository.countByTenantIdAndCustomerIdAndStatusAndCreatedAtGreaterThanEqual(
                tenantId, customerId, DeliveryStatus.SENT, dayStart) >= cap;
    }

    private boolean quietHours(String tenantId, DeliverySourceType sourceType) {
        if (sourceType != DeliverySourceType.CAMPAIGN && sourceType != DeliverySourceType.JOURNEY) {
            return false;
        }
        OrganizationDocument organization = organizationRepository.findById(tenantId).orElse(null);
        if (organization == null || !organization.isQuietHoursEnabled()) {
            return false;
        }
        ZoneId zone;
        try {
            zone = organization.getTimezone() == null || organization.getTimezone().isBlank()
                    ? ZoneOffset.UTC
                    : ZoneId.of(organization.getTimezone());
        } catch (Exception ignored) {
            zone = ZoneOffset.UTC;
        }
        int hour = Instant.now().atZone(zone).getHour();
        int start = organization.getQuietHoursStartHour();
        int end = organization.getQuietHoursEndHour();
        if (start == end) {
            return false;
        }
        if (start < end) {
            return hour >= start && hour < end;
        }
        return hour >= start || hour < end;
    }

    private String destination(CampaignChannel channel, CustomerProfileDocument profile) {
        return switch (channel) {
            case EMAIL -> profile.getEmail();
            case SMS, WHATSAPP, RCS -> profile.getPhone();
            case PUSH -> profile.getPushToken();
            case WEB_PUSH -> profile.getWebPushEndpoint();
            case IN_APP, CARDS, ON_SITE -> profile.getCustomerId();
        };
    }

    private DeliveryResult save(
            String tenantId,
            String customerId,
            CampaignChannel channel,
            DeliverySourceType sourceType,
            String sourceId,
            DeliveryResult result,
            String subject,
            String body,
            String deliveryId
    ) {
        DeliveryLogDocument log = new DeliveryLogDocument();
        log.setTenantId(tenantId);
        log.setDeliveryId(deliveryId);
        log.setSourceType(sourceType);
        log.setSourceId(sourceId);
        log.setCustomerId(customerId);
        log.setChannel(channel);
        log.setStatus(result.status());
        log.setDestination(result.destination());
        log.setProviderMessageId(result.providerMessageId());
        log.setError(result.error());
        log.setRenderedSubject(subject);
        log.setRenderedBody(body);
        deliveryLogRepository.save(log);
        return result;
    }

    private String nextDeliveryId() {
        return "dlv_" + UUID.randomUUID().toString().replace("-", "");
    }

    private DeliveryLogResponse toLog(DeliveryLogDocument log) {
        return new DeliveryLogResponse(
                log.getDeliveryId(),
                log.getSourceType(),
                log.getSourceId(),
                log.getCustomerId(),
                log.getChannel(),
                log.getStatus(),
                log.getDestination(),
                log.getProviderMessageId(),
                log.getError(),
                log.getRenderedSubject(),
                log.getRenderedBody(),
                log.getCreatedAt()
        );
    }

    private InAppMessageResponse toInbox(InAppMessageDocument message) {
        return new InAppMessageResponse(
                message.getMessageId(),
                message.getCustomerId(),
                message.getSourceId(),
                message.getTitle(),
                message.getBody(),
                message.isRead(),
                message.getDisplayType() == null ? "INBOX" : message.getDisplayType(),
                message.getCreatedAt()
        );
    }
}
