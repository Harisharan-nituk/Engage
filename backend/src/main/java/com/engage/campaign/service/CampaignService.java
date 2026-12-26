package com.engage.campaign.service;

import com.engage.audit.service.AuditService;
import com.engage.campaign.document.CampaignAudienceDocument;
import com.engage.campaign.document.CampaignDocument;
import com.engage.campaign.document.CampaignTriggerDocument;
import com.engage.campaign.dto.CampaignOverviewResponse;
import com.engage.campaign.dto.CampaignResponse;
import com.engage.campaign.dto.CreateCampaignRequest;
import com.engage.campaign.enums.AudienceBucket;
import com.engage.campaign.enums.CampaignKind;
import com.engage.campaign.enums.CampaignStatus;
import com.engage.campaign.repository.CampaignAudienceRepository;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.campaign.repository.CampaignTriggerRepository;
import com.engage.channel.service.ChannelConfigService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.consent.service.ConsentService;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.delivery.document.QueuedDeliveryDocument;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.enums.DeliveryStatus;
import com.engage.delivery.repository.QueuedDeliveryRepository;
import com.engage.delivery.service.DeliveryService;
import com.engage.organization.document.OrganizationDocument;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.segment.document.SegmentDocument;
import com.engage.subscription.service.SubscriptionService;
import com.engage.segment.document.SegmentMembershipDocument;
import com.engage.segment.enums.SegmentStatus;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.engage.segment.repository.SegmentRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CampaignService {

    private final CampaignRepository campaignRepository;
    private final CampaignAudienceRepository audienceRepository;
    private final CampaignTriggerRepository triggerRepository;
    private final SegmentRepository segmentRepository;
    private final SegmentMembershipRepository membershipRepository;
    private final OrganizationRepository organizationRepository;
    private final ChannelConfigService channelConfigService;
    private final ConsentService consentService;
    private final DeliveryService deliveryService;
    private final QueuedDeliveryRepository queuedDeliveryRepository;
    private final SubscriptionService subscriptionService;
    private final CustomerEventRepository eventRepository;
    private final CustomerProfileRepository profileRepository;
    private final AuditService auditService;

    public CampaignService(
            CampaignRepository campaignRepository,
            CampaignAudienceRepository audienceRepository,
            CampaignTriggerRepository triggerRepository,
            SegmentRepository segmentRepository,
            SegmentMembershipRepository membershipRepository,
            OrganizationRepository organizationRepository,
            ChannelConfigService channelConfigService,
            ConsentService consentService,
            DeliveryService deliveryService,
            QueuedDeliveryRepository queuedDeliveryRepository,
            SubscriptionService subscriptionService,
            CustomerEventRepository eventRepository,
            CustomerProfileRepository profileRepository,
            AuditService auditService
    ) {
        this.campaignRepository = campaignRepository;
        this.audienceRepository = audienceRepository;
        this.triggerRepository = triggerRepository;
        this.segmentRepository = segmentRepository;
        this.membershipRepository = membershipRepository;
        this.organizationRepository = organizationRepository;
        this.channelConfigService = channelConfigService;
        this.consentService = consentService;
        this.deliveryService = deliveryService;
        this.queuedDeliveryRepository = queuedDeliveryRepository;
        this.subscriptionService = subscriptionService;
        this.eventRepository = eventRepository;
        this.profileRepository = profileRepository;
        this.auditService = auditService;
    }

    public List<CampaignResponse> list() {
        return campaignRepository.findByTenantIdOrderByUpdatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public CampaignOverviewResponse overview() {
        String tenantId = TenantContext.requireTenantId();
        return new CampaignOverviewResponse(
                campaignRepository.countByTenantId(tenantId),
                campaignRepository.countByTenantIdAndStatus(tenantId, CampaignStatus.PUBLISHED)
        );
    }

    public CampaignResponse create(CreateCampaignRequest request) {
        String tenantId = TenantContext.requireTenantId();
        SegmentDocument segment = requireSegment(tenantId, request.segmentId());
        CampaignKind kind = request.kind() == null ? CampaignKind.ONE_TIME : request.kind();
        if (kind == CampaignKind.TRIGGERED && (request.triggerEventName() == null || request.triggerEventName().isBlank())) {
            throw ApiException.badRequest("Triggered campaigns require a trigger event name");
        }
        if (kind == CampaignKind.PERIODIC && (request.intervalHours() == null || request.intervalHours() < 1)) {
            throw ApiException.badRequest("Periodic campaigns require intervalHours of at least 1");
        }
        if (kind == CampaignKind.GEOFENCE && (request.geofenceLatitude() == null || request.geofenceLongitude() == null
                || request.geofenceRadiusMeters() == null || request.geofenceRadiusMeters() < 1)) {
            throw ApiException.badRequest("Geofence campaigns require latitude, longitude, and a radius in meters");
        }
        CampaignDocument campaign = new CampaignDocument();
        campaign.setTenantId(tenantId);
        campaign.setCampaignId("cmp_" + UUID.randomUUID().toString().replace("-", ""));
        campaign.setName(request.name().trim());
        campaign.setChannel(request.channel());
        campaign.setKind(kind);
        campaign.setTriggerEventName(blankToNull(request.triggerEventName()));
        campaign.setIntervalHours(request.intervalHours());
        campaign.setConversionEventName(blankToNull(request.conversionEventName()));
        campaign.setConversionWindowHours(request.conversionWindowHours() == null ? 72 : request.conversionWindowHours());
        campaign.setVariantBSubject(blankToNull(request.variantBSubject()));
        campaign.setVariantBBody(blankToNull(request.variantBBody()));
        campaign.setVariantBPercent(normalizeVariant(request.variantBPercent(), campaign.getVariantBBody()));
        campaign.setOptimizeSendTime(Boolean.TRUE.equals(request.optimizeSendTime()));
        campaign.setSubscriptionGroupId(blankToNull(request.subscriptionGroupId()));
        campaign.setDisplayType(blankToNull(request.displayType()));
        campaign.setCouponPoolId(blankToNull(request.couponPoolId()));
        campaign.setLocaleSubjects(request.localeSubjects());
        campaign.setLocaleBodies(request.localeBodies());
        campaign.setContentBlocks(request.contentBlocks());
        campaign.setGeofenceLatitude(request.geofenceLatitude());
        campaign.setGeofenceLongitude(request.geofenceLongitude());
        campaign.setGeofenceRadiusMeters(request.geofenceRadiusMeters());
        if (kind == CampaignKind.GEOFENCE && campaign.getTriggerEventName() == null) {
            campaign.setTriggerEventName("Location Updated");
        }
        campaign.setSegmentId(segment.getSegmentId());
        campaign.setSegmentName(segment.getName());
        campaign.setSubject(blankToNull(request.subject()));
        campaign.setBody(request.body().trim());
        campaign.setStatus(CampaignStatus.DRAFT);
        campaign.setHoldoutPercent(normalizeHoldout(request.holdoutPercent()));
        campaign.setAudienceCount(segment.getMemberCount());
        campaign.setDeliveryAttempted(false);
        campaign.setCreatedByUserId(TenantContext.requireUserId());
        campaign = campaignRepository.save(campaign);
        auditService.recordCurrent("CAMPAIGN_CREATED", "campaign", campaign.getCampaignId(), Map.of("name", campaign.getName()));
        return toResponse(campaign);
    }

    public CampaignResponse get(String campaignId) {
        return toResponse(require(campaignId));
    }

    public CampaignResponse update(String campaignId, CreateCampaignRequest request) {
        CampaignDocument campaign = require(campaignId);
        if (campaign.getStatus() != CampaignStatus.DRAFT) {
            throw ApiException.badRequest("Only draft campaigns can be edited");
        }
        String tenantId = TenantContext.requireTenantId();
        SegmentDocument segment = requireSegment(tenantId, request.segmentId());
        CampaignKind kind = request.kind() == null ? CampaignKind.ONE_TIME : request.kind();
        if (kind == CampaignKind.TRIGGERED && (request.triggerEventName() == null || request.triggerEventName().isBlank())) {
            throw ApiException.badRequest("Triggered campaigns require a trigger event name");
        }
        if (kind == CampaignKind.PERIODIC && (request.intervalHours() == null || request.intervalHours() < 1)) {
            throw ApiException.badRequest("Periodic campaigns require intervalHours of at least 1");
        }
        if (kind == CampaignKind.GEOFENCE && (request.geofenceLatitude() == null || request.geofenceLongitude() == null
                || request.geofenceRadiusMeters() == null || request.geofenceRadiusMeters() < 1)) {
            throw ApiException.badRequest("Geofence campaigns require latitude, longitude, and a radius in meters");
        }
        campaign.setName(request.name().trim());
        campaign.setChannel(request.channel());
        campaign.setKind(kind);
        campaign.setTriggerEventName(blankToNull(request.triggerEventName()));
        campaign.setIntervalHours(request.intervalHours());
        campaign.setConversionEventName(blankToNull(request.conversionEventName()));
        campaign.setConversionWindowHours(request.conversionWindowHours() == null ? 72 : request.conversionWindowHours());
        campaign.setVariantBSubject(blankToNull(request.variantBSubject()));
        campaign.setVariantBBody(blankToNull(request.variantBBody()));
        campaign.setVariantBPercent(normalizeVariant(request.variantBPercent(), campaign.getVariantBBody()));
        campaign.setOptimizeSendTime(Boolean.TRUE.equals(request.optimizeSendTime()));
        campaign.setSubscriptionGroupId(blankToNull(request.subscriptionGroupId()));
        campaign.setDisplayType(blankToNull(request.displayType()));
        campaign.setCouponPoolId(blankToNull(request.couponPoolId()));
        campaign.setLocaleSubjects(request.localeSubjects());
        campaign.setLocaleBodies(request.localeBodies());
        campaign.setContentBlocks(request.contentBlocks());
        campaign.setGeofenceLatitude(request.geofenceLatitude());
        campaign.setGeofenceLongitude(request.geofenceLongitude());
        campaign.setGeofenceRadiusMeters(request.geofenceRadiusMeters());
        if (kind == CampaignKind.GEOFENCE && campaign.getTriggerEventName() == null) {
            campaign.setTriggerEventName("Location Updated");
        }
        campaign.setSegmentId(segment.getSegmentId());
        campaign.setSegmentName(segment.getName());
        campaign.setSubject(blankToNull(request.subject()));
        campaign.setBody(request.body().trim());
        campaign.setHoldoutPercent(normalizeHoldout(request.holdoutPercent()));
        campaign.setAudienceCount(segment.getMemberCount());
        campaign = campaignRepository.save(campaign);
        auditService.recordCurrent("CAMPAIGN_UPDATED", "campaign", campaign.getCampaignId(), Map.of("name", campaign.getName()));
        return toResponse(campaign);
    }

    public CampaignResponse cloneCampaign(String campaignId) {
        CampaignDocument source = require(campaignId);
        CampaignDocument copy = new CampaignDocument();
        copy.setTenantId(source.getTenantId());
        copy.setCampaignId("cmp_" + UUID.randomUUID().toString().replace("-", ""));
        copy.setName(source.getName() + " copy");
        copy.setChannel(source.getChannel());
        copy.setKind(source.getKind());
        copy.setTriggerEventName(source.getTriggerEventName());
        copy.setIntervalHours(source.getIntervalHours());
        copy.setConversionEventName(source.getConversionEventName());
        copy.setConversionWindowHours(source.getConversionWindowHours());
        copy.setVariantBSubject(source.getVariantBSubject());
        copy.setVariantBBody(source.getVariantBBody());
        copy.setVariantBPercent(source.getVariantBPercent());
        copy.setOptimizeSendTime(source.isOptimizeSendTime());
        copy.setSubscriptionGroupId(source.getSubscriptionGroupId());
        copy.setDisplayType(source.getDisplayType());
        copy.setCouponPoolId(source.getCouponPoolId());
        copy.setLocaleSubjects(source.getLocaleSubjects());
        copy.setLocaleBodies(source.getLocaleBodies());
        copy.setContentBlocks(source.getContentBlocks());
        copy.setGeofenceLatitude(source.getGeofenceLatitude());
        copy.setGeofenceLongitude(source.getGeofenceLongitude());
        copy.setGeofenceRadiusMeters(source.getGeofenceRadiusMeters());
        copy.setSegmentId(source.getSegmentId());
        copy.setSegmentName(source.getSegmentName());
        copy.setSubject(source.getSubject());
        copy.setBody(source.getBody());
        copy.setStatus(CampaignStatus.DRAFT);
        copy.setHoldoutPercent(source.getHoldoutPercent());
        copy.setAudienceCount(source.getAudienceCount());
        copy.setDeliveryAttempted(false);
        copy.setCreatedByUserId(TenantContext.requireUserId());
        copy = campaignRepository.save(copy);
        auditService.recordCurrent("CAMPAIGN_CLONED", "campaign", copy.getCampaignId(), Map.of("sourceId", source.getCampaignId()));
        return toResponse(copy);
    }

    public DeliveryResult testSend(String campaignId, String customerId) {
        CampaignDocument campaign = require(campaignId);
        if (customerId == null || customerId.isBlank()) {
            throw ApiException.badRequest("customerId is required");
        }
        return sendToAudienceMember(campaign, customerId.trim(), AudienceBucket.TREATMENT);
    }

    public CampaignResponse submit(String campaignId) {
        CampaignDocument campaign = require(campaignId);
        if (campaign.getStatus() != CampaignStatus.DRAFT) {
            throw ApiException.badRequest("Only draft campaigns can be submitted");
        }
        refreshAudience(campaign);
        if (approvalRequired()) {
            campaign.setStatus(CampaignStatus.PENDING_APPROVAL);
        } else {
            campaign.setStatus(CampaignStatus.APPROVED);
            campaign.setApprovedAt(Instant.now());
            campaign.setApprovedByUserId(TenantContext.requireUserId());
        }
        campaign = campaignRepository.save(campaign);
        auditService.recordCurrent("CAMPAIGN_SUBMITTED", "campaign", campaign.getCampaignId(), Map.of("status", campaign.getStatus().name()));
        return toResponse(campaign);
    }

    public CampaignResponse approve(String campaignId) {
        CampaignDocument campaign = require(campaignId);
        if (campaign.getStatus() != CampaignStatus.PENDING_APPROVAL) {
            throw ApiException.badRequest("Only campaigns waiting for approval can be approved");
        }
        campaign.setStatus(CampaignStatus.APPROVED);
        campaign.setApprovedByUserId(TenantContext.requireUserId());
        campaign.setApprovedAt(Instant.now());
        campaign = campaignRepository.save(campaign);
        auditService.recordCurrent("CAMPAIGN_APPROVED", "campaign", campaign.getCampaignId(), Map.of());
        return toResponse(campaign);
    }

    public CampaignResponse stop(String campaignId) {
        CampaignDocument campaign = require(campaignId);
        if (campaign.getStatus() != CampaignStatus.PUBLISHED) {
            throw ApiException.badRequest("Only published campaigns can be stopped");
        }
        campaign.setStatus(CampaignStatus.ARCHIVED);
        campaign.setNextRunAt(null);
        campaign = campaignRepository.save(campaign);
        for (QueuedDeliveryDocument queued : queuedDeliveryRepository.findByTenantIdAndSourceIdAndStatus(
                campaign.getTenantId(), campaign.getCampaignId(), "QUEUED")) {
            queued.setStatus("CANCELLED");
            queuedDeliveryRepository.save(queued);
        }
        auditService.recordCurrent("CAMPAIGN_STOPPED", "campaign", campaign.getCampaignId(), Map.of());
        return toResponse(campaign);
    }

    public CampaignResponse publish(String campaignId) {
        CampaignDocument campaign = require(campaignId);
        if (campaign.getStatus() == CampaignStatus.PUBLISHED) {
            throw ApiException.badRequest("This campaign is already published");
        }
        if (approvalRequired() && campaign.getStatus() != CampaignStatus.APPROVED) {
            throw ApiException.badRequest("This organization requires campaign approval before publish");
        }
        if (campaign.getStatus() != CampaignStatus.APPROVED && campaign.getStatus() != CampaignStatus.DRAFT) {
            throw ApiException.badRequest("Only approved campaigns can be published");
        }
        refreshAudience(campaign);
        snapshotAudience(campaign);
        campaign.setStatus(CampaignStatus.PUBLISHED);
        campaign.setPublishedAt(Instant.now());
        CampaignKind kind = campaign.getKind() == null ? CampaignKind.ONE_TIME : campaign.getKind();
        boolean attempted = false;
        if (kind == CampaignKind.TRIGGERED || kind == CampaignKind.GEOFENCE) {
            attempted = false;
        } else {
            attempted = deliverTreatment(campaign);
            if (kind == CampaignKind.PERIODIC && campaign.getIntervalHours() != null) {
                campaign.setNextRunAt(Instant.now().plus(campaign.getIntervalHours(), ChronoUnit.HOURS));
            }
        }
        campaign.setDeliveryAttempted(attempted);
        campaign = campaignRepository.save(campaign);
        auditService.recordCurrent("CAMPAIGN_PUBLISHED", "campaign", campaign.getCampaignId(), Map.of(
                "audienceCount", campaign.getAudienceCount(),
                "deliveryAttempted", attempted
        ));
        return toResponse(campaign);
    }

    public void onEvent(String tenantId, String customerId, String eventId, String eventName) {
        if (customerId == null) {
            return;
        }
        for (CampaignDocument campaign : campaignRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId)) {
            if (campaign.getStatus() != CampaignStatus.PUBLISHED) {
                continue;
            }
            CampaignKind kind = campaign.getKind() == null ? CampaignKind.ONE_TIME : campaign.getKind();
            if (kind != CampaignKind.TRIGGERED && kind != CampaignKind.GEOFENCE) {
                continue;
            }
            String expected = campaign.getTriggerEventName() == null && kind == CampaignKind.GEOFENCE
                    ? "Location Updated"
                    : campaign.getTriggerEventName();
            if (expected == null || !expected.equals(eventName)) {
                continue;
            }
            if (kind == CampaignKind.GEOFENCE && !insideGeofence(tenantId, campaign, eventId)) {
                continue;
            }
            boolean member = membershipRepository.findByTenantIdAndSegmentIdAndCustomerId(tenantId, campaign.getSegmentId(), customerId).isPresent();
            if (!member) {
                continue;
            }
            if (subscriptionService.isUnsubscribed(tenantId, campaign.getSubscriptionGroupId(), customerId)) {
                continue;
            }
            if (consentService.isOptedOut(tenantId, customerId, campaign.getChannel())) {
                continue;
            }
            if (triggerRepository.findByTenantIdAndCampaignIdAndCustomerIdAndEventId(tenantId, campaign.getCampaignId(), customerId, eventId).isPresent()) {
                continue;
            }
            CampaignTriggerDocument trigger = new CampaignTriggerDocument();
            trigger.setTenantId(tenantId);
            trigger.setTriggerId("ctg_" + UUID.randomUUID().toString().replace("-", ""));
            trigger.setCampaignId(campaign.getCampaignId());
            trigger.setCustomerId(customerId);
            trigger.setEventId(eventId);
            trigger.setEventName(eventName);
            DeliveryResult result = sendToAudienceMember(campaign, customerId, AudienceBucket.TREATMENT);
            trigger.setDeliveryAttempted(result.attempted());
            triggerRepository.save(trigger);
            if (result.attempted()) {
                campaign.setDeliveryAttempted(true);
                campaignRepository.save(campaign);
            }
        }
    }

    public void runDuePeriodicCampaigns() {
        Instant now = Instant.now();
        for (CampaignDocument campaign : campaignRepository.findByStatus(CampaignStatus.PUBLISHED)) {
            if (campaign.getKind() != CampaignKind.PERIODIC || campaign.getNextRunAt() == null || campaign.getNextRunAt().isAfter(now)) {
                continue;
            }
            snapshotAudience(campaign);
            boolean attempted = deliverTreatment(campaign);
            campaign.setDeliveryAttempted(campaign.isDeliveryAttempted() || attempted);
            int hours = campaign.getIntervalHours() == null ? 24 : campaign.getIntervalHours();
            campaign.setNextRunAt(now.plus(hours, ChronoUnit.HOURS));
            campaignRepository.save(campaign);
        }
    }

    public void flushQueuedDeliveries() {
        int hour = Instant.now().atZone(java.time.ZoneOffset.UTC).getHour();
        for (QueuedDeliveryDocument queued : queuedDeliveryRepository.findByStatus("QUEUED")) {
            if (queued.getPreferredHourUtc() != hour) {
                continue;
            }
            DeliveryResult result = deliveryService.deliverToCustomer(
                    queued.getTenantId(),
                    queued.getCustomerId(),
                    queued.getChannel(),
                    queued.getSubject(),
                    queued.getBody(),
                    queued.getSourceType(),
                    queued.getSourceId()
            );
            queued.setStatus(result.attempted() ? result.status().name() : "QUEUED");
            if (result.status() == DeliveryStatus.SKIPPED) {
                queued.setStatus("SKIPPED");
            }
            queuedDeliveryRepository.save(queued);
        }
    }

    public List<String> historyForCustomer(String tenantId, String customerId) {
        List<String> segmentIds = membershipRepository.findByTenantIdAndCustomerId(tenantId, customerId).stream()
                .map(SegmentMembershipDocument::getSegmentId)
                .toList();
        return campaignRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId).stream()
                .filter(campaign -> campaign.getStatus() == CampaignStatus.PUBLISHED)
                .filter(campaign -> segmentIds.contains(campaign.getSegmentId()))
                .map(campaign -> campaign.getName() + " · " + campaign.getChannel().name() + " · "
                        + (campaign.isDeliveryAttempted() ? "published, delivery attempted" : "published, delivery not attempted"))
                .toList();
    }

    private boolean deliverTreatment(CampaignDocument campaign) {
        if (!deliveryService.isReady(campaign.getTenantId(), campaign.getChannel())) {
            return false;
        }
        boolean attempted = false;
        for (CampaignAudienceDocument assignment : audienceRepository.findByTenantIdAndCampaignId(campaign.getTenantId(), campaign.getCampaignId())) {
            if (assignment.getBucket() == AudienceBucket.HOLDOUT) {
                continue;
            }
            DeliveryResult result = sendToAudienceMember(campaign, assignment.getCustomerId(), assignment.getBucket());
            if (result.attempted() || result.status() == DeliveryStatus.SKIPPED) {
                attempted = attempted || result.attempted();
            }
        }
        return attempted || deliveryService.isReady(campaign.getTenantId(), campaign.getChannel());
    }

    private DeliveryResult sendToAudienceMember(CampaignDocument campaign, String customerId, AudienceBucket bucket) {
        String subject = campaign.getSubject();
        String body = campaign.getBody();
        if (bucket == AudienceBucket.VARIANT_B && campaign.getVariantBBody() != null) {
            subject = campaign.getVariantBSubject() == null ? campaign.getSubject() : campaign.getVariantBSubject();
            body = campaign.getVariantBBody();
        }
        CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(campaign.getTenantId(), customerId).orElse(null);
        if (profile != null && profile.getLanguage() != null && !profile.getLanguage().isBlank()) {
            String language = profile.getLanguage().trim();
            if (campaign.getLocaleBodies() != null && campaign.getLocaleBodies().get(language) != null) {
                body = campaign.getLocaleBodies().get(language);
            }
            if (campaign.getLocaleSubjects() != null && campaign.getLocaleSubjects().get(language) != null) {
                subject = campaign.getLocaleSubjects().get(language);
            }
        }
        if (campaign.isOptimizeSendTime()) {
            int preferred = deliveryService.preferredHourUtc(campaign.getTenantId(), customerId);
            int current = Instant.now().atZone(java.time.ZoneOffset.UTC).getHour();
            if (preferred != current) {
                QueuedDeliveryDocument queued = new QueuedDeliveryDocument();
                queued.setTenantId(campaign.getTenantId());
                queued.setQueueId("que_" + UUID.randomUUID().toString().replace("-", ""));
                queued.setCustomerId(customerId);
                queued.setChannel(campaign.getChannel());
                queued.setSubject(subject);
                queued.setBody(body);
                queued.setSourceType(DeliverySourceType.CAMPAIGN);
                queued.setSourceId(campaign.getCampaignId());
                queued.setPreferredHourUtc(preferred);
                queued.setStatus("QUEUED");
                queuedDeliveryRepository.save(queued);
                return DeliveryResult.skipped("Queued for the customer's stored best hour");
            }
        }
        return deliveryService.deliverToCustomer(
                campaign.getTenantId(),
                customerId,
                campaign.getChannel(),
                subject,
                body,
                DeliverySourceType.CAMPAIGN,
                campaign.getCampaignId()
        );
    }

    private void refreshAudience(CampaignDocument campaign) {
        SegmentDocument segment = requireSegment(campaign.getTenantId(), campaign.getSegmentId());
        campaign.setSegmentName(segment.getName());
        AudienceSplit split = splitAudience(campaign);
        campaign.setAudienceCount(split.treatment());
        campaign.setHoldoutCount(split.holdout());
    }

    private void snapshotAudience(CampaignDocument campaign) {
        audienceRepository.deleteByTenantIdAndCampaignId(campaign.getTenantId(), campaign.getCampaignId());
        AudienceSplit split = splitAudience(campaign);
        campaign.setAudienceCount(split.treatment());
        campaign.setHoldoutCount(split.holdout());
        for (String customerId : split.treatmentIds()) {
            saveAudience(campaign, customerId, AudienceBucket.TREATMENT);
        }
        for (String customerId : split.variantBIds()) {
            saveAudience(campaign, customerId, AudienceBucket.VARIANT_B);
        }
        for (String customerId : split.holdoutIds()) {
            saveAudience(campaign, customerId, AudienceBucket.HOLDOUT);
        }
    }

    private void saveAudience(CampaignDocument campaign, String customerId, AudienceBucket bucket) {
        CampaignAudienceDocument assignment = new CampaignAudienceDocument();
        assignment.setTenantId(campaign.getTenantId());
        assignment.setCampaignId(campaign.getCampaignId());
        assignment.setCustomerId(customerId);
        assignment.setBucket(bucket);
        audienceRepository.save(assignment);
    }

    private AudienceSplit splitAudience(CampaignDocument campaign) {
        List<String> treatment = new ArrayList<>();
        List<String> variantB = new ArrayList<>();
        List<String> holdout = new ArrayList<>();
        int holdoutPercent = campaign.getHoldoutPercent();
        int variantPercent = campaign.getVariantBPercent();
        for (SegmentMembershipDocument membership : membershipRepository.findByTenantIdAndSegmentId(campaign.getTenantId(), campaign.getSegmentId())) {
            if (consentService.isOptedOut(campaign.getTenantId(), membership.getCustomerId(), campaign.getChannel())) {
                continue;
            }
            if (subscriptionService.isUnsubscribed(campaign.getTenantId(), campaign.getSubscriptionGroupId(), membership.getCustomerId())) {
                continue;
            }
            int bucket = Math.floorMod((campaign.getCampaignId() + membership.getCustomerId()).hashCode(), 100);
            if (holdoutPercent > 0 && bucket < holdoutPercent) {
                holdout.add(membership.getCustomerId());
            } else if (variantPercent > 0 && bucket < holdoutPercent + variantPercent) {
                variantB.add(membership.getCustomerId());
            } else {
                treatment.add(membership.getCustomerId());
            }
        }
        return new AudienceSplit(treatment, variantB, holdout);
    }

    private int normalizeHoldout(Integer holdoutPercent) {
        if (holdoutPercent == null) {
            return 0;
        }
        if (holdoutPercent < 0 || holdoutPercent > 50) {
            throw ApiException.badRequest("Holdout percent must be between 0 and 50");
        }
        return holdoutPercent;
    }

    private int normalizeVariant(Integer variantBPercent, String variantBBody) {
        if (variantBBody == null) {
            return 0;
        }
        int value = variantBPercent == null ? 50 : variantBPercent;
        if (value < 1 || value > 50) {
            throw ApiException.badRequest("Variant B percent must be between 1 and 50");
        }
        return value;
    }

    private record AudienceSplit(List<String> treatmentIds, List<String> variantBIds, List<String> holdoutIds) {
        long treatment() { return treatmentIds.size() + variantBIds.size(); }
        long holdout() { return holdoutIds.size(); }
    }

    private boolean approvalRequired() {
        OrganizationDocument organization = organizationRepository.findById(TenantContext.requireTenantId())
                .orElseThrow(() -> ApiException.notFound("Organization not found"));
        return organization.isCampaignApprovalRequired();
    }

    private CampaignDocument require(String campaignId) {
        return campaignRepository.findByTenantIdAndCampaignId(TenantContext.requireTenantId(), campaignId)
                .orElseThrow(() -> ApiException.notFound("Campaign not found"));
    }

    private SegmentDocument requireSegment(String tenantId, String segmentId) {
        return segmentRepository.findByTenantIdAndSegmentId(tenantId, segmentId)
                .filter(segment -> segment.getStatus() == SegmentStatus.ACTIVE)
                .orElseThrow(() -> ApiException.badRequest("Audience segment was not found"));
    }

    private CampaignResponse toResponse(CampaignDocument campaign) {
        return new CampaignResponse(
                campaign.getCampaignId(),
                campaign.getName(),
                campaign.getChannel(),
                campaign.getKind() == null ? CampaignKind.ONE_TIME : campaign.getKind(),
                campaign.getTriggerEventName(),
                campaign.getIntervalHours(),
                campaign.getNextRunAt(),
                campaign.getConversionEventName(),
                campaign.getConversionWindowHours(),
                campaign.getVariantBSubject(),
                campaign.getVariantBBody(),
                campaign.getVariantBPercent(),
                campaign.isOptimizeSendTime(),
                campaign.getSubscriptionGroupId(),
                campaign.getDisplayType(),
                campaign.getCouponPoolId(),
                campaign.getLocaleSubjects(),
                campaign.getLocaleBodies(),
                campaign.getGeofenceLatitude(),
                campaign.getGeofenceLongitude(),
                campaign.getGeofenceRadiusMeters(),
                campaign.getSegmentId(),
                campaign.getSegmentName(),
                campaign.getSubject(),
                campaign.getBody(),
                campaign.getStatus(),
                campaign.getAudienceCount(),
                campaign.getHoldoutPercent(),
                campaign.getHoldoutCount(),
                campaign.isDeliveryAttempted(),
                channelConfigService.isConfigured(campaign.getTenantId(), campaign.getChannel()),
                channelConfigService.isDeliveryReady(campaign.getTenantId(), campaign.getChannel()),
                campaign.getApprovedAt(),
                campaign.getPublishedAt(),
                campaign.getCreatedAt(),
                campaign.getContentBlocks()
        );
    }

    private boolean insideGeofence(String tenantId, CampaignDocument campaign, String eventId) {
        CustomerEventDocument event = eventRepository.findByTenantIdAndEventId(tenantId, eventId).orElse(null);
        if (event == null || event.getProperties() == null
                || campaign.getGeofenceLatitude() == null || campaign.getGeofenceLongitude() == null
                || campaign.getGeofenceRadiusMeters() == null) {
            return false;
        }
        Double latitude = number(event.getProperties().get("latitude"));
        Double longitude = number(event.getProperties().get("longitude"));
        if (latitude == null || longitude == null) {
            return false;
        }
        return haversineMeters(campaign.getGeofenceLatitude(), campaign.getGeofenceLongitude(), latitude, longitude)
                <= campaign.getGeofenceRadiusMeters();
    }

    private Double number(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text) {
            try {
                return Double.parseDouble(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double earth = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * earth * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
