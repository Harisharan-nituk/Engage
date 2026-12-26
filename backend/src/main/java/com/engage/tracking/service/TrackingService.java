package com.engage.tracking.service;

import com.engage.campaign.enums.CampaignChannel;
import com.engage.common.exception.ApiException;
import com.engage.config.PublicProperties;
import com.engage.consent.service.ConsentService;
import com.engage.delivery.document.DeliveryLogDocument;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.enums.DeliveryStatus;
import com.engage.delivery.repository.DeliveryLogRepository;
import com.engage.tracking.document.MessageEngagementDocument;
import com.engage.tracking.document.TrackingLinkDocument;
import com.engage.tracking.enums.EngagementKind;
import com.engage.tracking.repository.MessageEngagementRepository;
import com.engage.tracking.repository.TrackingLinkRepository;
import com.engage.webhook.service.WebhookService;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TrackingService {

    private static final Pattern URL = Pattern.compile("https?://[^\\s<>\"']+");
    private static final byte[] PIXEL = new byte[] {
            71, 73, 70, 56, 57, 97, 1, 0, 1, 0, (byte) 128, 0, 0, (byte) 255, (byte) 255, (byte) 255,
            0, 0, 0, 33, (byte) 249, 4, 1, 0, 0, 0, 0, 44, 0, 0, 0, 0, 1, 0, 1, 0, 0, 2, 2, 68, 1, 0, 59
    };

    private final TrackingLinkRepository trackingLinkRepository;
    private final MessageEngagementRepository engagementRepository;
    private final DeliveryLogRepository deliveryLogRepository;
    private final ConsentService consentService;
    private final PublicProperties publicProperties;
    private final WebhookService webhookService;
    private final PreferenceService preferenceService;

    public TrackingService(
            TrackingLinkRepository trackingLinkRepository,
            MessageEngagementRepository engagementRepository,
            DeliveryLogRepository deliveryLogRepository,
            ConsentService consentService,
            PublicProperties publicProperties,
            WebhookService webhookService,
            PreferenceService preferenceService
    ) {
        this.trackingLinkRepository = trackingLinkRepository;
        this.engagementRepository = engagementRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.consentService = consentService;
        this.publicProperties = publicProperties;
        this.webhookService = webhookService;
        this.preferenceService = preferenceService;
    }

    public PreparedMessage prepare(
            String tenantId,
            String customerId,
            String deliveryId,
            CampaignChannel channel,
            DeliverySourceType sourceType,
            String sourceId,
            String subject,
            String body
    ) {
        if (customerId == null || customerId.isBlank()) {
            return new PreparedMessage(subject, body == null ? "" : body);
        }
        String text = body == null ? "" : body;
        if (channel == CampaignChannel.EMAIL) {
            return new PreparedMessage(subject, toHtml(tenantId, customerId, deliveryId, channel, sourceType, sourceId, text));
        }
        return new PreparedMessage(subject, rewritePlainUrls(tenantId, customerId, deliveryId, channel, sourceType, sourceId, text));
    }

    public byte[] recordOpen(String token) {
        TrackingLinkDocument link = require(token, EngagementKind.OPEN);
        recordIfSent(link, null);
        return PIXEL;
    }

    public String recordClick(String token) {
        TrackingLinkDocument link = require(token, EngagementKind.CLICK);
        recordIfSent(link, link.getDestinationUrl());
        return link.getDestinationUrl();
    }

    public String recordUnsubscribe(String token) {
        TrackingLinkDocument link = require(token, EngagementKind.UNSUBSCRIBE);
        if (recordIfSent(link, null) && link.getCustomerId() != null && link.getChannel() != null) {
            consentService.optOut(link.getTenantId(), link.getCustomerId(), link.getChannel());
        }
        return "You have been unsubscribed from this channel.";
    }

    public void recordInAppOpen(String tenantId, String customerId, String deliveryId, String sourceId, CampaignChannel channel) {
        if (deliveryId == null) {
            return;
        }
        if (engagementRepository.existsByTenantIdAndDeliveryIdAndKind(tenantId, deliveryId, EngagementKind.OPEN)) {
            return;
        }
        saveEngagement(tenantId, deliveryId, customerId, DeliverySourceType.CAMPAIGN, sourceId, channel, EngagementKind.OPEN, null);
    }

    public void recordInboxOpen(DeliveryLogDocument log) {
        if (log == null || log.getStatus() != DeliveryStatus.SENT) {
            return;
        }
        if (engagementRepository.existsByTenantIdAndDeliveryIdAndKind(log.getTenantId(), log.getDeliveryId(), EngagementKind.OPEN)) {
            return;
        }
        saveEngagement(
                log.getTenantId(),
                log.getDeliveryId(),
                log.getCustomerId(),
                log.getSourceType(),
                log.getSourceId(),
                log.getChannel(),
                EngagementKind.OPEN,
                null
        );
    }

    private String toHtml(
            String tenantId,
            String customerId,
            String deliveryId,
            CampaignChannel channel,
            DeliverySourceType sourceType,
            String sourceId,
            String text
    ) {
        Map<String, String> replacements = new LinkedHashMap<>();
        Matcher matcher = URL.matcher(text);
        StringBuffer rewritten = new StringBuffer();
        while (matcher.find()) {
            String original = matcher.group();
            String token = saveLink(tenantId, customerId, deliveryId, channel, sourceType, sourceId, EngagementKind.CLICK, original);
            replacements.put(original, apiBase() + "/api/v1/track/click/" + token);
            matcher.appendReplacement(rewritten, Matcher.quoteReplacement(escape(original)));
        }
        matcher.appendTail(rewritten);
        String htmlBody = rewritten.toString();
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            htmlBody = htmlBody.replace(escape(entry.getKey()), "<a href=\"" + entry.getValue() + "\">" + escape(entry.getKey()) + "</a>");
        }
        htmlBody = htmlBody.replace("\n", "<br/>");
        String openToken = saveLink(tenantId, customerId, deliveryId, channel, sourceType, sourceId, EngagementKind.OPEN, null);
        String unsubscribeToken = saveLink(tenantId, customerId, deliveryId, channel, sourceType, sourceId, EngagementKind.UNSUBSCRIBE, null);
        String preferenceToken = preferenceService.issue(tenantId, customerId);
        return "<!DOCTYPE html><html><body data-engage-html=\"true\">"
                + htmlBody
                + "<img src=\"" + apiBase() + "/api/v1/track/open/" + openToken + "\" width=\"1\" height=\"1\" alt=\"\" />"
                + "<p><a href=\"" + apiBase() + "/api/v1/track/unsubscribe/" + unsubscribeToken + "\">Unsubscribe</a></p>"
                + "<p><a href=\"" + appBase() + "/preferences/" + preferenceToken + "\">Manage preferences</a></p>"
                + "</body></html>";
    }

    private String rewritePlainUrls(
            String tenantId,
            String customerId,
            String deliveryId,
            CampaignChannel channel,
            DeliverySourceType sourceType,
            String sourceId,
            String text
    ) {
        Matcher matcher = URL.matcher(text);
        StringBuffer rewritten = new StringBuffer();
        while (matcher.find()) {
            String original = matcher.group();
            String token = saveLink(tenantId, customerId, deliveryId, channel, sourceType, sourceId, EngagementKind.CLICK, original);
            matcher.appendReplacement(rewritten, Matcher.quoteReplacement(apiBase() + "/api/v1/track/click/" + token));
        }
        matcher.appendTail(rewritten);
        return rewritten.toString();
    }

    private String saveLink(
            String tenantId,
            String customerId,
            String deliveryId,
            CampaignChannel channel,
            DeliverySourceType sourceType,
            String sourceId,
            EngagementKind kind,
            String destinationUrl
    ) {
        TrackingLinkDocument link = new TrackingLinkDocument();
        link.setToken(UUID.randomUUID().toString().replace("-", ""));
        link.setTenantId(tenantId);
        link.setDeliveryId(deliveryId);
        link.setCustomerId(customerId);
        link.setChannel(channel);
        link.setSourceType(sourceType);
        link.setSourceId(sourceId);
        link.setKind(kind);
        link.setDestinationUrl(destinationUrl);
        trackingLinkRepository.save(link);
        return link.getToken();
    }

    private TrackingLinkDocument require(String token, EngagementKind kind) {
        TrackingLinkDocument link = trackingLinkRepository.findByToken(token)
                .orElseThrow(() -> ApiException.notFound("Tracking link not found"));
        if (link.getKind() != kind) {
            throw ApiException.badRequest("Tracking link type does not match");
        }
        return link;
    }

    private boolean recordIfSent(TrackingLinkDocument link, String destinationUrl) {
        DeliveryLogDocument log = deliveryLogRepository.findByTenantIdAndDeliveryId(link.getTenantId(), link.getDeliveryId()).orElse(null);
        if (log == null || log.getStatus() != DeliveryStatus.SENT) {
            return false;
        }
        if (link.getKind() != EngagementKind.CLICK
                && engagementRepository.existsByTenantIdAndDeliveryIdAndKind(link.getTenantId(), link.getDeliveryId(), link.getKind())) {
            return true;
        }
        saveEngagement(
                link.getTenantId(),
                link.getDeliveryId(),
                link.getCustomerId(),
                link.getSourceType(),
                link.getSourceId(),
                link.getChannel(),
                link.getKind(),
                destinationUrl
        );
        return true;
    }

    private void saveEngagement(
            String tenantId,
            String deliveryId,
            String customerId,
            DeliverySourceType sourceType,
            String sourceId,
            CampaignChannel channel,
            EngagementKind kind,
            String destinationUrl
    ) {
        MessageEngagementDocument engagement = new MessageEngagementDocument();
        engagement.setEngagementId("eng_" + UUID.randomUUID().toString().replace("-", ""));
        engagement.setTenantId(tenantId);
        engagement.setDeliveryId(deliveryId);
        engagement.setCustomerId(customerId);
        engagement.setSourceType(sourceType);
        engagement.setSourceId(sourceId);
        engagement.setChannel(channel);
        engagement.setKind(kind);
        engagement.setDestinationUrl(destinationUrl);
        engagementRepository.save(engagement);
        webhookService.dispatch(tenantId, "message." + kind.name().toLowerCase(), Map.of(
                "deliveryId", deliveryId,
                "customerId", customerId == null ? "" : customerId,
                "sourceId", sourceId == null ? "" : sourceId,
                "kind", kind.name()
        ));
    }

    private String apiBase() {
        String base = publicProperties.apiBaseUrl();
        if (base == null || base.isBlank()) {
            return "http://localhost:8080";
        }
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    private String appBase() {
        String base = publicProperties.appBaseUrl();
        if (base == null || base.isBlank()) {
            return "http://localhost:5173";
        }
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    public record PreparedMessage(String subject, String body) {
    }

    public static boolean isHttpUrl(String value) {
        try {
            URI uri = URI.create(value);
            return uri.getScheme() != null && (uri.getScheme().equals("http") || uri.getScheme().equals("https"));
        } catch (Exception ignored) {
            return false;
        }
    }
}
