package com.engage.event.service;

import com.engage.common.api.PageResponse;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.dto.UpsertCustomerRequest;
import com.engage.customer.dto.UpsertCustomerResponse;
import com.engage.customer.service.CustomerService;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.dto.BatchIngestRequest;
import com.engage.event.dto.EventOverviewResponse;
import com.engage.event.dto.EventResponse;
import com.engage.event.dto.IngestEventRequest;
import com.engage.event.dto.IngestEventResponse;
import com.engage.campaign.service.CampaignService;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.journey.service.JourneyExecutionService;
import com.engage.segment.service.SegmentService;
import com.engage.transactional.service.TransactionalService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class EventService {

    private static final Pattern EVENT_NAME = Pattern.compile("^[A-Za-z][A-Za-z0-9_.: -]{0,79}$");

    private final CustomerEventRepository eventRepository;
    private final CustomerService customerService;
    private final MongoTemplate mongoTemplate;
    private final SegmentService segmentService;
    private final TransactionalService transactionalService;
    private final JourneyExecutionService journeyExecutionService;
    private final CampaignService campaignService;

    public EventService(
            CustomerEventRepository eventRepository,
            CustomerService customerService,
            MongoTemplate mongoTemplate,
            SegmentService segmentService,
            TransactionalService transactionalService,
            JourneyExecutionService journeyExecutionService,
            CampaignService campaignService
    ) {
        this.eventRepository = eventRepository;
        this.customerService = customerService;
        this.mongoTemplate = mongoTemplate;
        this.segmentService = segmentService;
        this.transactionalService = transactionalService;
        this.journeyExecutionService = journeyExecutionService;
        this.campaignService = campaignService;
    }

    public IngestEventResponse ingest(IngestEventRequest request) {
        String tenantId = TenantContext.requireTenantId();
        validate(request);

        String eventId = request.eventId() == null || request.eventId().isBlank()
                ? "evt_" + UUID.randomUUID().toString().replace("-", "")
                : request.eventId().trim();

        return eventRepository.findByTenantIdAndEventId(tenantId, eventId)
                .map(existing -> new IngestEventResponse(toResponse(existing), true, false, existing.getConflictId() != null, existing.getConflictId()))
                .orElseGet(() -> storeNew(tenantId, eventId, request));
    }

    public List<IngestEventResponse> ingestBatch(BatchIngestRequest request) {
        List<IngestEventResponse> results = new ArrayList<>();
        for (IngestEventRequest event : request.events()) {
            results.add(ingest(event));
        }
        return results;
    }

    public PageResponse<EventResponse> list(String customerId, String eventName, int page, int size) {
        String tenantId = TenantContext.requireTenantId();
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Query query = new Query(Criteria.where("tenantId").is(tenantId));
        if (customerId != null && !customerId.isBlank()) {
            query.addCriteria(Criteria.where("customerId").is(customerId.trim()));
        }
        if (eventName != null && !eventName.isBlank()) {
            query.addCriteria(Criteria.where("eventName").is(eventName.trim()));
        }
        long total = mongoTemplate.count(query, CustomerEventDocument.class);
        query.with(PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "occurredAt")));
        List<EventResponse> items = mongoTemplate.find(query, CustomerEventDocument.class).stream()
                .map(this::toResponse)
                .toList();
        return PageResponse.of(items, safePage, safeSize, total);
    }

    public EventResponse get(String eventId) {
        return eventRepository.findByTenantIdAndEventId(TenantContext.requireTenantId(), eventId)
                .map(this::toResponse)
                .orElseThrow(() -> ApiException.notFound("Event not found"));
    }

    public EventOverviewResponse overview() {
        return new EventOverviewResponse(eventRepository.countByTenantId(TenantContext.requireTenantId()));
    }

    private IngestEventResponse storeNew(String tenantId, String eventId, IngestEventRequest request) {
        UpsertCustomerResponse identity = customerService.upsert(new UpsertCustomerRequest(
                request.customerId(),
                request.externalId(),
                request.anonymousId(),
                request.email(),
                request.phone(),
                null, null, null, null, null, null, null, null
        ));

        CustomerEventDocument event = new CustomerEventDocument();
        event.setTenantId(tenantId);
        event.setEventId(eventId);
        event.setEventName(request.eventName().trim());
        event.setOccurredAt(request.occurredAt() == null ? Instant.now() : request.occurredAt());
        event.setAnonymousId(blankToNull(request.anonymousId()));
        event.setProperties(request.properties() == null ? Map.of() : request.properties());
        event.setSource(blankToNull(request.source()));
        event.setPlatform(blankToNull(request.platform()));
        event.setSessionId(blankToNull(request.sessionId()));

        if (identity.conflict()) {
            event.setConflictId(identity.conflictId());
        } else {
            event.setCustomerId(identity.customer().customerId());
        }

        try {
            event = eventRepository.save(event);
            if (event.getCustomerId() != null) {
                segmentService.refreshCustomer(tenantId, event.getCustomerId());
                transactionalService.onEvent(tenantId, event.getCustomerId(), event.getEventId(), event.getEventName());
                journeyExecutionService.onEvent(tenantId, event.getCustomerId());
                campaignService.onEvent(tenantId, event.getCustomerId(), event.getEventId(), event.getEventName());
            }
        } catch (DuplicateKeyException ex) {
            CustomerEventDocument existing = eventRepository.findByTenantIdAndEventId(tenantId, eventId)
                    .orElseThrow(() -> ex);
            return new IngestEventResponse(toResponse(existing), true, false, existing.getConflictId() != null, existing.getConflictId());
        }

        return new IngestEventResponse(
                toResponse(event),
                false,
                identity.created(),
                identity.conflict(),
                identity.conflictId()
        );
    }

    private void validate(IngestEventRequest request) {
        if (!EVENT_NAME.matcher(request.eventName().trim()).matches()) {
            throw ApiException.badRequest("eventName must start with a letter and use letters, numbers, spaces, or _ . : -");
        }
        if (request.properties() != null && request.properties().size() > 50) {
            throw ApiException.badRequest("An event can include at most 50 properties");
        }
        boolean hasIdentity = notBlank(request.customerId())
                || notBlank(request.externalId())
                || notBlank(request.anonymousId())
                || notBlank(request.email())
                || notBlank(request.phone());
        if (!hasIdentity) {
            throw ApiException.badRequest("Provide a customerId, externalId, email, phone, or anonymousId");
        }
    }

    private EventResponse toResponse(CustomerEventDocument event) {
        return new EventResponse(
                event.getEventId(),
                event.getCustomerId(),
                event.getAnonymousId(),
                event.getEventName(),
                event.getOccurredAt(),
                event.getProperties(),
                event.getSource(),
                event.getPlatform(),
                event.getSessionId(),
                event.getConflictId(),
                event.getCreatedAt()
        );
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
