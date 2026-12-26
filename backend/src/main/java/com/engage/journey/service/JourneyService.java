package com.engage.journey.service;

import com.engage.audit.service.AuditService;
import com.engage.campaign.document.CampaignDocument;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.journey.document.JourneyDocument;
import com.engage.journey.document.JourneyStep;
import com.engage.journey.dto.CreateJourneyRequest;
import com.engage.journey.dto.JourneyOverviewResponse;
import com.engage.journey.dto.JourneyResponse;
import com.engage.journey.dto.JourneyStepRequest;
import com.engage.journey.dto.JourneyStepResponse;
import com.engage.journey.enums.JourneyStatus;
import com.engage.journey.enums.JourneyStepType;
import com.engage.journey.document.JourneyEnrollmentDocument;
import com.engage.journey.repository.JourneyEnrollmentRepository;
import com.engage.journey.repository.JourneyRepository;
import com.engage.segment.document.SegmentDocument;
import com.engage.segment.document.SegmentMembershipDocument;
import com.engage.segment.enums.SegmentStatus;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.engage.segment.repository.SegmentRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class JourneyService {

    private final JourneyRepository journeyRepository;
    private final JourneyEnrollmentRepository enrollmentRepository;
    private final SegmentRepository segmentRepository;
    private final SegmentMembershipRepository membershipRepository;
    private final CampaignRepository campaignRepository;
    private final AuditService auditService;

    public JourneyService(
            JourneyRepository journeyRepository,
            JourneyEnrollmentRepository enrollmentRepository,
            SegmentRepository segmentRepository,
            SegmentMembershipRepository membershipRepository,
            CampaignRepository campaignRepository,
            AuditService auditService
    ) {
        this.journeyRepository = journeyRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.segmentRepository = segmentRepository;
        this.membershipRepository = membershipRepository;
        this.campaignRepository = campaignRepository;
        this.auditService = auditService;
    }

    public List<JourneyResponse> list() {
        return journeyRepository.findByTenantIdOrderByUpdatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public JourneyOverviewResponse overview() {
        String tenantId = TenantContext.requireTenantId();
        return new JourneyOverviewResponse(
                journeyRepository.countByTenantId(tenantId),
                journeyRepository.countByTenantIdAndStatus(tenantId, JourneyStatus.PUBLISHED)
        );
    }

    public JourneyResponse create(CreateJourneyRequest request) {
        String tenantId = TenantContext.requireTenantId();
        SegmentDocument segment = requireSegment(tenantId, request.segmentId());
        JourneyDocument journey = new JourneyDocument();
        journey.setTenantId(tenantId);
        journey.setJourneyId("jny_" + UUID.randomUUID().toString().replace("-", ""));
        journey.setName(request.name().trim());
        journey.setSegmentId(segment.getSegmentId());
        journey.setSegmentName(segment.getName());
        journey.setStatus(JourneyStatus.DRAFT);
        journey.setSteps(toSteps(tenantId, request.steps()));
        journey.setExecutionAttempted(false);
        journey.setCreatedByUserId(TenantContext.requireUserId());
        journey = journeyRepository.save(journey);
        auditService.recordCurrent("JOURNEY_CREATED", "journey", journey.getJourneyId(), Map.of("name", journey.getName()));
        return toResponse(journey);
    }

    public JourneyResponse get(String journeyId) {
        return toResponse(require(journeyId));
    }

    public JourneyResponse update(String journeyId, CreateJourneyRequest request) {
        JourneyDocument journey = require(journeyId);
        if (journey.getStatus() != JourneyStatus.DRAFT) {
            throw ApiException.badRequest("Only draft journeys can be edited");
        }
        String tenantId = TenantContext.requireTenantId();
        SegmentDocument segment = requireSegment(tenantId, request.segmentId());
        journey.setName(request.name().trim());
        journey.setSegmentId(segment.getSegmentId());
        journey.setSegmentName(segment.getName());
        journey.setSteps(toSteps(tenantId, request.steps()));
        journey = journeyRepository.save(journey);
        auditService.recordCurrent("JOURNEY_UPDATED", "journey", journey.getJourneyId(), Map.of("name", journey.getName()));
        return toResponse(journey);
    }

    public JourneyResponse publish(String journeyId) {
        JourneyDocument journey = require(journeyId);
        if (journey.getStatus() != JourneyStatus.DRAFT) {
            throw ApiException.badRequest("Only draft journeys can be published");
        }
        if (journey.getSteps() == null || journey.getSteps().isEmpty()) {
            throw ApiException.badRequest("A journey needs at least one step before publish");
        }
        requireSegment(journey.getTenantId(), journey.getSegmentId());
        journey.setStatus(JourneyStatus.PUBLISHED);
        journey.setPublishedAt(Instant.now());
        journey.setExecutionAttempted(false);
        journey = journeyRepository.save(journey);
        auditService.recordCurrent("JOURNEY_PUBLISHED", "journey", journey.getJourneyId(), Map.of(
                "executionAttempted", false
        ));
        return toResponse(journey);
    }

    public List<String> historyForCustomer(String tenantId, String customerId) {
        List<JourneyEnrollmentDocument> enrollments = enrollmentRepository.findByTenantIdAndCustomerId(tenantId, customerId);
        if (!enrollments.isEmpty()) {
            return enrollments.stream()
                    .map(enrollment -> {
                        JourneyDocument journey = journeyRepository.findByTenantIdAndJourneyId(tenantId, enrollment.getJourneyId()).orElse(null);
                        String name = journey == null ? enrollment.getJourneyId() : journey.getName();
                        return name + " · enrolled · " + enrollment.getStatus().name()
                                + (enrollment.isDeliveryAttempted() ? " · delivery attempted" : " · delivery not attempted");
                    })
                    .toList();
        }
        List<String> segmentIds = membershipRepository.findByTenantIdAndCustomerId(tenantId, customerId).stream()
                .map(SegmentMembershipDocument::getSegmentId)
                .toList();
        return journeyRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId).stream()
                .filter(journey -> journey.getStatus() == JourneyStatus.PUBLISHED)
                .filter(journey -> segmentIds.contains(journey.getSegmentId()))
                .map(journey -> journey.getName() + " · published, execution not attempted")
                .toList();
    }

    private List<JourneyStep> toSteps(String tenantId, List<JourneyStepRequest> requests) {
        List<JourneyStep> steps = new ArrayList<>();
        for (JourneyStepRequest request : requests) {
            JourneyStep step = new JourneyStep();
            step.setType(request.type());
            if (request.type() == JourneyStepType.WAIT) {
                if (request.waitHours() == null || request.waitHours() < 1) {
                    throw ApiException.badRequest("Wait steps require waitHours of at least 1");
                }
                step.setWaitHours(request.waitHours());
            } else if (request.type() == JourneyStepType.CAMPAIGN) {
                if (request.campaignId() == null || request.campaignId().isBlank()) {
                    throw ApiException.badRequest("Campaign steps require a campaignId");
                }
                CampaignDocument campaign = campaignRepository.findByTenantIdAndCampaignId(tenantId, request.campaignId().trim())
                        .orElseThrow(() -> ApiException.badRequest("Journey campaign was not found"));
                step.setCampaignId(campaign.getCampaignId());
                step.setCampaignName(campaign.getName());
            } else if (request.type() == JourneyStepType.EVENT || request.type() == JourneyStepType.CONDITION) {
                if (request.eventName() == null || request.eventName().isBlank()) {
                    throw ApiException.badRequest(request.type().name() + " steps require an event name");
                }
                step.setEventName(request.eventName().trim());
            }
            steps.add(step);
        }
        return steps;
    }

    private JourneyDocument require(String journeyId) {
        return journeyRepository.findByTenantIdAndJourneyId(TenantContext.requireTenantId(), journeyId)
                .orElseThrow(() -> ApiException.notFound("Journey not found"));
    }

    private SegmentDocument requireSegment(String tenantId, String segmentId) {
        return segmentRepository.findByTenantIdAndSegmentId(tenantId, segmentId)
                .filter(segment -> segment.getStatus() == SegmentStatus.ACTIVE)
                .orElseThrow(() -> ApiException.badRequest("Journey segment was not found"));
    }

    private JourneyResponse toResponse(JourneyDocument journey) {
        List<JourneyStepResponse> steps = journey.getSteps() == null ? List.of() : journey.getSteps().stream()
                .map(step -> new JourneyStepResponse(
                        step.getType(),
                        step.getWaitHours(),
                        step.getCampaignId(),
                        step.getCampaignName(),
                        step.getEventName()
                ))
                .toList();
        return new JourneyResponse(
                journey.getJourneyId(),
                journey.getName(),
                journey.getSegmentId(),
                journey.getSegmentName(),
                journey.getStatus(),
                steps,
                journey.isExecutionAttempted(),
                true,
                journey.getPublishedAt(),
                journey.getCreatedAt()
        );
    }
}
