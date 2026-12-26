package com.engage.journey.service;

import com.engage.campaign.document.CampaignDocument;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.service.DeliveryService;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.journey.document.JourneyDocument;
import com.engage.journey.document.JourneyEnrollmentDocument;
import com.engage.journey.document.JourneyStep;
import com.engage.journey.dto.JourneyEnrollmentResponse;
import com.engage.journey.enums.EnrollmentStatus;
import com.engage.journey.enums.JourneyStatus;
import com.engage.journey.enums.JourneyStepType;
import com.engage.journey.repository.JourneyEnrollmentRepository;
import com.engage.journey.repository.JourneyRepository;
import com.engage.segment.document.SegmentMembershipDocument;
import com.engage.segment.repository.SegmentMembershipRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class JourneyExecutionService {

    private final JourneyRepository journeyRepository;
    private final JourneyEnrollmentRepository enrollmentRepository;
    private final SegmentMembershipRepository membershipRepository;
    private final CustomerEventRepository eventRepository;
    private final CampaignRepository campaignRepository;
    private final DeliveryService deliveryService;

    public JourneyExecutionService(
            JourneyRepository journeyRepository,
            JourneyEnrollmentRepository enrollmentRepository,
            SegmentMembershipRepository membershipRepository,
            CustomerEventRepository eventRepository,
            CampaignRepository campaignRepository,
            DeliveryService deliveryService
    ) {
        this.journeyRepository = journeyRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.membershipRepository = membershipRepository;
        this.eventRepository = eventRepository;
        this.campaignRepository = campaignRepository;
        this.deliveryService = deliveryService;
    }

    public List<JourneyEnrollmentResponse> execute(String journeyId) {
        String tenantId = TenantContext.requireTenantId();
        JourneyDocument journey = journeyRepository.findByTenantIdAndJourneyId(tenantId, journeyId)
                .orElseThrow(() -> ApiException.notFound("Journey not found"));
        if (journey.getStatus() != JourneyStatus.PUBLISHED) {
            throw ApiException.badRequest("Only published journeys can be executed");
        }
        for (JourneyEnrollmentDocument enrollment : enrollmentRepository.findByTenantIdAndJourneyIdOrderByEnrolledAtDesc(tenantId, journeyId)) {
            advance(journey, enrollment);
        }
        for (SegmentMembershipDocument membership : membershipRepository.findByTenantIdAndSegmentId(tenantId, journey.getSegmentId())) {
            if (enrollmentRepository.findByTenantIdAndJourneyIdAndCustomerId(tenantId, journeyId, membership.getCustomerId()).isPresent()) {
                continue;
            }
            JourneyEnrollmentDocument enrollment = new JourneyEnrollmentDocument();
            enrollment.setTenantId(tenantId);
            enrollment.setEnrollmentId("enr_" + UUID.randomUUID().toString().replace("-", ""));
            enrollment.setJourneyId(journeyId);
            enrollment.setCustomerId(membership.getCustomerId());
            enrollment.setStatus(EnrollmentStatus.ACTIVE);
            enrollment.setCurrentStepIndex(0);
            enrollment.setStepStartedAt(Instant.now());
            enrollment.setDeliveryAttempted(false);
            enrollment = enrollmentRepository.save(enrollment);
            advance(journey, enrollment);
        }
        journey.setExecutionAttempted(true);
        journeyRepository.save(journey);
        return list(journeyId);
    }

    public List<JourneyEnrollmentResponse> list(String journeyId) {
        String tenantId = TenantContext.requireTenantId();
        journeyRepository.findByTenantIdAndJourneyId(tenantId, journeyId)
                .orElseThrow(() -> ApiException.notFound("Journey not found"));
        return enrollmentRepository.findByTenantIdAndJourneyIdOrderByEnrolledAtDesc(tenantId, journeyId).stream()
                .map(this::toResponse)
                .toList();
    }

    public void onEvent(String tenantId, String customerId) {
        if (customerId == null) {
            return;
        }
        for (JourneyEnrollmentDocument enrollment : enrollmentRepository.findByTenantIdAndCustomerIdAndStatusNot(
                tenantId, customerId, EnrollmentStatus.COMPLETED)) {
            JourneyDocument journey = journeyRepository.findByTenantIdAndJourneyId(tenantId, enrollment.getJourneyId()).orElse(null);
            if (journey != null && journey.getStatus() == JourneyStatus.PUBLISHED) {
                advance(journey, enrollment);
            }
        }
    }

    private void advance(JourneyDocument journey, JourneyEnrollmentDocument enrollment) {
        if (enrollment.getStatus() == EnrollmentStatus.COMPLETED) {
            return;
        }
        List<JourneyStep> steps = journey.getSteps() == null ? List.of() : journey.getSteps();
        Instant now = Instant.now();
        int index = enrollment.getCurrentStepIndex();
        Instant stepStartedAt = enrollment.getStepStartedAt() == null ? now : enrollment.getStepStartedAt();
        while (index < steps.size()) {
            JourneyStep step = steps.get(index);
            if (step.getType() == JourneyStepType.CAMPAIGN) {
                CampaignDocument campaign = campaignRepository
                        .findByTenantIdAndCampaignId(enrollment.getTenantId(), step.getCampaignId())
                        .orElse(null);
                if (campaign != null) {
                    DeliveryResult result = deliveryService.deliverToCustomer(
                            enrollment.getTenantId(),
                            enrollment.getCustomerId(),
                            campaign.getChannel(),
                            campaign.getSubject(),
                            campaign.getBody(),
                            DeliverySourceType.JOURNEY,
                            journey.getJourneyId()
                    );
                    if (result.attempted()) {
                        enrollment.setDeliveryAttempted(true);
                    }
                }
                index++;
                stepStartedAt = now;
                continue;
            }
            if (step.getType() == JourneyStepType.WAIT) {
                Instant readyAt = stepStartedAt.plus(step.getWaitHours() == null ? 1 : step.getWaitHours(), ChronoUnit.HOURS);
                if (now.isBefore(readyAt)) {
                    enrollment.setStatus(EnrollmentStatus.WAITING);
                    enrollment.setCurrentStepIndex(index);
                    enrollment.setStepStartedAt(stepStartedAt);
                    enrollmentRepository.save(enrollment);
                    return;
                }
                index++;
                stepStartedAt = now;
                continue;
            }
            if (step.getType() == JourneyStepType.CONDITION) {
                boolean matched = eventRepository.findByTenantIdAndCustomerIdAndEventName(
                                enrollment.getTenantId(), enrollment.getCustomerId(), step.getEventName())
                        .stream()
                        .map(CustomerEventDocument::getOccurredAt)
                        .anyMatch(occurredAt -> occurredAt != null);
                if (!matched) {
                    enrollment.setCurrentStepIndex(steps.size());
                    enrollment.setStatus(EnrollmentStatus.COMPLETED);
                    enrollment.setCompletedAt(now);
                    enrollmentRepository.save(enrollment);
                    return;
                }
                index++;
                stepStartedAt = now;
                continue;
            }
            if (step.getType() == JourneyStepType.EVENT) {
                Instant started = stepStartedAt;
                boolean matched = eventRepository.findByTenantIdAndCustomerIdAndEventName(
                                enrollment.getTenantId(), enrollment.getCustomerId(), step.getEventName())
                        .stream()
                        .map(CustomerEventDocument::getOccurredAt)
                        .anyMatch(occurredAt -> occurredAt != null && !occurredAt.isBefore(started));
                if (!matched) {
                    enrollment.setStatus(EnrollmentStatus.WAITING);
                    enrollment.setCurrentStepIndex(index);
                    enrollment.setStepStartedAt(stepStartedAt);
                    enrollmentRepository.save(enrollment);
                    return;
                }
                index++;
                stepStartedAt = now;
            }
        }
        enrollment.setCurrentStepIndex(index);
        enrollment.setStepStartedAt(stepStartedAt);
        enrollment.setStatus(EnrollmentStatus.COMPLETED);
        enrollment.setCompletedAt(now);
        enrollmentRepository.save(enrollment);
    }

    private JourneyEnrollmentResponse toResponse(JourneyEnrollmentDocument enrollment) {
        return new JourneyEnrollmentResponse(
                enrollment.getEnrollmentId(),
                enrollment.getJourneyId(),
                enrollment.getCustomerId(),
                enrollment.getStatus(),
                enrollment.getCurrentStepIndex(),
                enrollment.getStepStartedAt(),
                enrollment.getEnrolledAt(),
                enrollment.getCompletedAt(),
                enrollment.isDeliveryAttempted()
        );
    }
}
