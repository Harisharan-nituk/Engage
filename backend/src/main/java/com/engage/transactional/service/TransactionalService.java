package com.engage.transactional.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.consent.service.ConsentService;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.service.DeliveryService;
import com.engage.organization.document.OrganizationDocument;
import com.engage.organization.repository.OrganizationRepository;
import com.engage.transactional.document.TransactionalMessageDocument;
import com.engage.transactional.document.TransactionalTriggerDocument;
import com.engage.transactional.dto.CreateTransactionalRequest;
import com.engage.transactional.dto.TransactionalMessageResponse;
import com.engage.transactional.dto.TransactionalTriggerResponse;
import com.engage.transactional.enums.TransactionalStatus;
import com.engage.transactional.repository.TransactionalMessageRepository;
import com.engage.transactional.repository.TransactionalTriggerRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TransactionalService {

    private final TransactionalMessageRepository messageRepository;
    private final TransactionalTriggerRepository triggerRepository;
    private final ConsentService consentService;
    private final OrganizationRepository organizationRepository;
    private final DeliveryService deliveryService;
    private final AuditService auditService;

    public TransactionalService(
            TransactionalMessageRepository messageRepository,
            TransactionalTriggerRepository triggerRepository,
            ConsentService consentService,
            OrganizationRepository organizationRepository,
            DeliveryService deliveryService,
            AuditService auditService
    ) {
        this.messageRepository = messageRepository;
        this.triggerRepository = triggerRepository;
        this.consentService = consentService;
        this.organizationRepository = organizationRepository;
        this.deliveryService = deliveryService;
        this.auditService = auditService;
    }

    public List<TransactionalMessageResponse> list() {
        return messageRepository.findByTenantIdOrderByUpdatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toMessage)
                .toList();
    }

    public List<TransactionalTriggerResponse> triggers() {
        return triggerRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toTrigger)
                .toList();
    }

    public TransactionalMessageResponse create(CreateTransactionalRequest request) {
        TransactionalMessageDocument message = new TransactionalMessageDocument();
        message.setTenantId(TenantContext.requireTenantId());
        message.setMessageId("txn_" + UUID.randomUUID().toString().replace("-", ""));
        message.setName(request.name().trim());
        message.setEventName(request.eventName().trim());
        message.setChannel(request.channel());
        message.setSubject(blankToNull(request.subject()));
        message.setBody(request.body().trim());
        message.setStatus(TransactionalStatus.DRAFT);
        message.setCreatedByUserId(TenantContext.requireUserId());
        message = messageRepository.save(message);
        auditService.recordCurrent("TRANSACTIONAL_CREATED", "transactional", message.getMessageId(), Map.of("name", message.getName()));
        return toMessage(message);
    }

    public TransactionalMessageResponse publish(String messageId) {
        TransactionalMessageDocument message = messageRepository
                .findByTenantIdAndMessageId(TenantContext.requireTenantId(), messageId)
                .orElseThrow(() -> ApiException.notFound("Transactional message not found"));
        if (message.getStatus() == TransactionalStatus.PUBLISHED) {
            throw ApiException.badRequest("This transactional message is already published");
        }
        message.setStatus(TransactionalStatus.PUBLISHED);
        message.setPublishedAt(Instant.now());
        message = messageRepository.save(message);
        auditService.recordCurrent("TRANSACTIONAL_PUBLISHED", "transactional", message.getMessageId(), Map.of());
        return toMessage(message);
    }

    public void onEvent(String tenantId, String customerId, String eventId, String eventName) {
        if (customerId == null) {
            return;
        }
        List<TransactionalMessageDocument> messages = messageRepository
                .findByTenantIdAndEventNameAndStatus(tenantId, eventName, TransactionalStatus.PUBLISHED);
        int cap = organizationRepository.findById(tenantId)
                .map(OrganizationDocument::getMaxMessagesPerCustomerPerDay)
                .orElse(0);
        Instant dayStart = Instant.now().truncatedTo(ChronoUnit.DAYS);
        for (TransactionalMessageDocument message : messages) {
            TransactionalTriggerDocument trigger = new TransactionalTriggerDocument();
            trigger.setTenantId(tenantId);
            trigger.setTriggerId("trg_" + UUID.randomUUID().toString().replace("-", ""));
            trigger.setMessageId(message.getMessageId());
            trigger.setMessageName(message.getName());
            trigger.setCustomerId(customerId);
            trigger.setEventId(eventId);
            trigger.setEventName(eventName);
            trigger.setChannel(message.getChannel());
            trigger.setDeliveryAttempted(false);
            boolean optedOut = consentService.isOptedOut(tenantId, customerId, message.getChannel());
            trigger.setSkippedDueToConsent(optedOut);
            boolean capped = !optedOut && cap > 0 && triggerRepository
                    .countByTenantIdAndCustomerIdAndCreatedAtGreaterThanEqualAndSkippedDueToConsentFalseAndSkippedDueToFrequencyCapFalse(
                            tenantId, customerId, dayStart) >= cap;
            trigger.setSkippedDueToFrequencyCap(capped);
            if (!optedOut && !capped) {
                DeliveryResult result = deliveryService.deliverToCustomer(
                        tenantId,
                        customerId,
                        message.getChannel(),
                        message.getSubject(),
                        message.getBody(),
                        DeliverySourceType.TRANSACTIONAL,
                        trigger.getTriggerId()
                );
                trigger.setDeliveryAttempted(result.attempted());
            }
            triggerRepository.save(trigger);
        }
    }

    private TransactionalMessageResponse toMessage(TransactionalMessageDocument message) {
        return new TransactionalMessageResponse(
                message.getMessageId(),
                message.getName(),
                message.getEventName(),
                message.getChannel(),
                message.getSubject(),
                message.getBody(),
                message.getStatus(),
                message.getPublishedAt(),
                message.getCreatedAt()
        );
    }

    private TransactionalTriggerResponse toTrigger(TransactionalTriggerDocument trigger) {
        return new TransactionalTriggerResponse(
                trigger.getTriggerId(),
                trigger.getMessageId(),
                trigger.getMessageName(),
                trigger.getCustomerId(),
                trigger.getEventId(),
                trigger.getEventName(),
                trigger.getChannel(),
                trigger.isDeliveryAttempted(),
                trigger.isSkippedDueToConsent(),
                trigger.isSkippedDueToFrequencyCap(),
                trigger.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
