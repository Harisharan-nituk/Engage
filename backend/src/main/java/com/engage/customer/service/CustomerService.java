package com.engage.customer.service;

import com.engage.audit.service.AuditService;
import com.engage.common.api.PageResponse;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.document.CustomerIdentityDocument;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.document.IdentityConflictDocument;
import com.engage.customer.document.ProfileMergeDocument;
import com.engage.customer.dto.Customer360Response;
import com.engage.customer.dto.CustomerOverviewResponse;
import com.engage.customer.dto.CustomerSummaryResponse;
import com.engage.customer.dto.IdentityConflictResponse;
import com.engage.customer.dto.MergeCustomerRequest;
import com.engage.customer.dto.ResolveConflictRequest;
import com.engage.customer.dto.SaveDeviceRequest;
import com.engage.customer.dto.UpsertCustomerRequest;
import com.engage.customer.dto.UpsertCustomerResponse;
import com.engage.customer.enums.ConflictStatus;
import com.engage.customer.enums.IdentityType;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerIdentityRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.customer.repository.IdentityConflictRepository;
import com.engage.customer.repository.ProfileMergeRepository;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.campaign.service.CampaignService;
import com.engage.journey.service.JourneyService;
import com.engage.segment.service.SegmentService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class CustomerService {

    private static final Pattern CUSTOMER_ID = Pattern.compile("^[A-Za-z0-9._-]{1,120}$");

    private final CustomerProfileRepository profileRepository;
    private final CustomerIdentityRepository identityRepository;
    private final IdentityConflictRepository conflictRepository;
    private final ProfileMergeRepository mergeRepository;
    private final CustomerEventRepository eventRepository;
    private final IdentityResolver identityResolver;
    private final CustomAttributeService customAttributeService;
    private final MongoTemplate mongoTemplate;
    private final AuditService auditService;
    private final SegmentService segmentService;
    private final CampaignService campaignService;
    private final JourneyService journeyService;

    public CustomerService(
            CustomerProfileRepository profileRepository,
            CustomerIdentityRepository identityRepository,
            IdentityConflictRepository conflictRepository,
            ProfileMergeRepository mergeRepository,
            CustomerEventRepository eventRepository,
            IdentityResolver identityResolver,
            CustomAttributeService customAttributeService,
            MongoTemplate mongoTemplate,
            AuditService auditService,
            SegmentService segmentService,
            CampaignService campaignService,
            JourneyService journeyService
    ) {
        this.profileRepository = profileRepository;
        this.identityRepository = identityRepository;
        this.conflictRepository = conflictRepository;
        this.mergeRepository = mergeRepository;
        this.eventRepository = eventRepository;
        this.identityResolver = identityResolver;
        this.customAttributeService = customAttributeService;
        this.mongoTemplate = mongoTemplate;
        this.auditService = auditService;
        this.segmentService = segmentService;
        this.campaignService = campaignService;
        this.journeyService = journeyService;
    }

    public PageResponse<CustomerSummaryResponse> list(String query, int page, int size) {
        String tenantId = TenantContext.requireTenantId();
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Query mongoQuery = activeProfileQuery(tenantId, query);
        long total = mongoTemplate.count(mongoQuery, CustomerProfileDocument.class);
        mongoQuery.with(PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "updatedAt")));
        List<CustomerSummaryResponse> items = mongoTemplate.find(mongoQuery, CustomerProfileDocument.class).stream()
                .map(this::toSummary)
                .toList();
        return PageResponse.of(items, safePage, safeSize, total);
    }

    public CustomerOverviewResponse overview() {
        String tenantId = TenantContext.requireTenantId();
        return new CustomerOverviewResponse(
                profileRepository.countByTenantIdAndStatus(tenantId, ProfileStatus.ACTIVE),
                conflictRepository.countByTenantIdAndStatus(tenantId, ConflictStatus.OPEN)
        );
    }

    public UpsertCustomerResponse upsert(UpsertCustomerRequest request) {
        String tenantId = TenantContext.requireTenantId();
        customAttributeService.validate(tenantId, request.customAttributes());
        Map<IdentityType, String> identities = identityResolver.normalize(request);
        String requestedCustomerId = normalizeCustomerId(request.customerId());
        if (identities.isEmpty() && requestedCustomerId == null) {
            throw ApiException.badRequest("Provide a customerId, externalId, email, phone, or anonymousId");
        }

        Set<String> matches = identityResolver.matchingCustomerIds(tenantId, identities);
        if (requestedCustomerId != null) {
            CustomerProfileDocument existing = profileRepository.findByTenantIdAndCustomerId(tenantId, requestedCustomerId).orElse(null);
            if (existing != null) {
                String activeId = identityResolver.activeCustomerId(tenantId, requestedCustomerId);
                if (activeId == null) {
                    throw ApiException.badRequest("This customerId belongs to a merged or deleted profile");
                }
                matches.add(activeId);
            }
        }

        if (matches.size() > 1) {
            IdentityConflictDocument conflict = openConflict(tenantId, matches, identities);
            return new UpsertCustomerResponse(null, false, true, conflict.getId());
        }

        if (matches.size() == 1) {
            CustomerProfileDocument profile = requireActive(tenantId, matches.iterator().next());
            applyProfileFields(profile, request, identities);
            profile = profileRepository.save(profile);
            attachIdentities(tenantId, profile.getCustomerId(), identities);
            segmentService.refreshCustomer(tenantId, profile.getCustomerId());
            auditService.recordCurrent("CUSTOMER_UPDATED", "customer", profile.getCustomerId(), Map.of());
            return new UpsertCustomerResponse(toSummary(profile), false, false, null);
        }

        if (requestedCustomerId != null && profileRepository.findByTenantIdAndCustomerId(tenantId, requestedCustomerId).isPresent()) {
            throw ApiException.conflict("customerId is already in use");
        }

        CustomerProfileDocument created = new CustomerProfileDocument();
        created.setTenantId(tenantId);
        created.setCustomerId(requestedCustomerId == null ? "cus_" + UUID.randomUUID().toString().replace("-", "") : requestedCustomerId);
        created.setStatus(ProfileStatus.ACTIVE);
        created.setRegistrationDate(Instant.now());
        created.setCustomAttributes(new LinkedHashMap<>());
        applyProfileFields(created, request, identities);
        created = profileRepository.save(created);
        attachIdentities(tenantId, created.getCustomerId(), identities);
        segmentService.refreshCustomer(tenantId, created.getCustomerId());
        auditService.recordCurrent("CUSTOMER_CREATED", "customer", created.getCustomerId(), Map.of());
        return new UpsertCustomerResponse(toSummary(created), true, false, null);
    }

    public Customer360Response get(String customerId) {
        String tenantId = TenantContext.requireTenantId();
        String activeId = identityResolver.activeCustomerId(tenantId, customerId);
        if (activeId == null) {
            throw ApiException.notFound("Customer not found");
        }
        CustomerProfileDocument profile = requireActive(tenantId, activeId);
        List<Customer360Response.IdentityResponse> identities = identityRepository
                .findByTenantIdAndCustomerId(tenantId, activeId)
                .stream()
                .map(identity -> new Customer360Response.IdentityResponse(identity.getType(), identity.getValue(), identity.getCreatedAt()))
                .toList();
        List<CustomerEventDocument> events = eventRepository.findByTenantIdAndCustomerId(
                tenantId,
                activeId,
                PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "occurredAt"))
        ).getContent();
        long eventCount = eventRepository.countByTenantIdAndCustomerId(tenantId, activeId);
        return new Customer360Response(
                profile.getCustomerId(),
                profile.getExternalId(),
                profile.getEmail(),
                profile.getPhone(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getGender(),
                profile.getDateOfBirth(),
                profile.getCountry(),
                profile.getCity(),
                profile.getLanguage(),
                profile.getCustomAttributes(),
                profile.getRegistrationDate(),
                profile.getLastActiveAt(),
                profile.getStatus(),
                identities,
                events.stream().map(event -> new Customer360Response.EventSummaryResponse(
                        event.getEventId(),
                        event.getEventName(),
                        event.getOccurredAt(),
                        event.getProperties(),
                        event.getSource()
                )).toList(),
                eventCount,
                segmentService.membershipNames(tenantId, activeId),
                campaignService.historyForCustomer(tenantId, activeId),
                journeyService.historyForCustomer(tenantId, activeId)
        );
    }

    public CustomerSummaryResponse update(String customerId, UpsertCustomerRequest request) {
        UpsertCustomerRequest withId = new UpsertCustomerRequest(
                customerId,
                request.externalId(),
                request.anonymousId(),
                request.email(),
                request.phone(),
                request.firstName(),
                request.lastName(),
                request.gender(),
                request.dateOfBirth(),
                request.country(),
                request.city(),
                request.language(),
                request.customAttributes()
        );
        UpsertCustomerResponse response = upsert(withId);
        if (response.conflict()) {
            throw ApiException.conflict("Identity conflict " + response.conflictId() + " must be resolved before this update can be applied");
        }
        return response.customer();
    }

    public CustomerSummaryResponse saveDevices(String customerId, SaveDeviceRequest request) {
        String tenantId = TenantContext.requireTenantId();
        CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .filter(item -> item.getStatus() == ProfileStatus.ACTIVE)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        if (request.pushToken() != null) {
            profile.setPushToken(blankToNull(request.pushToken()));
        }
        if (request.webPushEndpoint() != null) {
            profile.setWebPushEndpoint(blankToNull(request.webPushEndpoint()));
        }
        if (request.webPushP256dh() != null) {
            profile.setWebPushP256dh(blankToNull(request.webPushP256dh()));
        }
        if (request.webPushAuth() != null) {
            profile.setWebPushAuth(blankToNull(request.webPushAuth()));
        }
        profile = profileRepository.save(profile);
        auditService.recordCurrent("CUSTOMER_DEVICES_UPDATED", "customer", profile.getCustomerId(), Map.of());
        return toSummary(profile);
    }

    public CustomerSummaryResponse merge(String survivingCustomerId, MergeCustomerRequest request) {
        String tenantId = TenantContext.requireTenantId();
        CustomerProfileDocument surviving = mergeProfiles(tenantId, survivingCustomerId, request.sourceCustomerId());
        auditService.recordCurrent("CUSTOMER_MERGED", "customer", surviving.getCustomerId(), Map.of("sourceCustomerId", request.sourceCustomerId()));
        return toSummary(surviving);
    }

    public List<IdentityConflictResponse> listOpenConflicts() {
        return conflictRepository.findByTenantIdAndStatusOrderByCreatedAtDesc(
                        TenantContext.requireTenantId(),
                        ConflictStatus.OPEN
                ).stream()
                .map(this::toConflict)
                .toList();
    }

    public IdentityConflictResponse resolveConflict(String conflictId, ResolveConflictRequest request) {
        String tenantId = TenantContext.requireTenantId();
        IdentityConflictDocument conflict = conflictRepository.findByIdAndTenantId(conflictId, tenantId)
                .orElseThrow(() -> ApiException.notFound("Identity conflict not found"));
        if (conflict.getStatus() != ConflictStatus.OPEN) {
            throw ApiException.badRequest("This identity conflict is already resolved");
        }

        String action = request.action().trim().toUpperCase(Locale.ROOT);
        if ("KEEP_SEPARATE".equals(action)) {
            conflict.setStatus(ConflictStatus.RESOLVED_KEPT_SEPARATE);
        } else if ("MERGE".equals(action)) {
            if (request.survivingCustomerId() == null || request.survivingCustomerId().isBlank()) {
                throw ApiException.badRequest("survivingCustomerId is required to merge");
            }
            if (!conflict.getCustomerIds().contains(request.survivingCustomerId())) {
                throw ApiException.badRequest("survivingCustomerId must be one of the conflicting profiles");
            }
            for (String customerId : conflict.getCustomerIds()) {
                if (!customerId.equals(request.survivingCustomerId())) {
                    mergeProfiles(tenantId, request.survivingCustomerId(), customerId);
                }
            }
            Map<IdentityType, String> incoming = fromStored(conflict.getIncomingIdentities());
            attachIdentities(tenantId, request.survivingCustomerId(), incoming);
            CustomerProfileDocument surviving = requireActive(tenantId, request.survivingCustomerId());
            applyIdentityFields(surviving, incoming);
            surviving.setLastActiveAt(Instant.now());
            profileRepository.save(surviving);
            segmentService.refreshCustomer(tenantId, request.survivingCustomerId());
            eventRepository.findByTenantIdAndConflictId(tenantId, conflict.getId()).forEach(event -> {
                event.setCustomerId(request.survivingCustomerId());
                event.setConflictId(null);
                eventRepository.save(event);
            });
            conflict.setStatus(ConflictStatus.RESOLVED_MERGED);
        } else {
            throw ApiException.badRequest("action must be MERGE or KEEP_SEPARATE");
        }

        conflict.setResolvedByUserId(TenantContext.requireUserId());
        conflict.setResolvedAt(Instant.now());
        conflict = conflictRepository.save(conflict);
        auditService.recordCurrent("IDENTITY_CONFLICT_RESOLVED", "identity_conflict", conflict.getId(), Map.of("action", action));
        return toConflict(conflict);
    }

    private CustomerProfileDocument mergeProfiles(String tenantId, String survivingCustomerId, String sourceCustomerId) {
        if (survivingCustomerId.equals(sourceCustomerId)) {
            throw ApiException.badRequest("A profile cannot be merged into itself");
        }
        CustomerProfileDocument surviving = requireActive(tenantId, survivingCustomerId);
        CustomerProfileDocument source = requireActive(tenantId, sourceCustomerId);
        copyMissingFields(surviving, source);
        String survivingId = surviving.getCustomerId();
        identityRepository.findByTenantIdAndCustomerId(tenantId, source.getCustomerId()).forEach(identity -> {
            identity.setCustomerId(survivingId);
            identityRepository.save(identity);
        });
        eventRepository.findByTenantIdAndCustomerId(tenantId, source.getCustomerId()).forEach(event -> {
            event.setCustomerId(survivingId);
            eventRepository.save(event);
        });
        source.setStatus(ProfileStatus.MERGED);
        source.setMergedIntoCustomerId(surviving.getCustomerId());
        profileRepository.save(source);
        surviving.setLastActiveAt(Instant.now());
        surviving = profileRepository.save(surviving);
        segmentService.refreshCustomer(tenantId, source.getCustomerId());
        segmentService.refreshCustomer(tenantId, surviving.getCustomerId());

        ProfileMergeDocument merge = new ProfileMergeDocument();
        merge.setTenantId(tenantId);
        merge.setSurvivingCustomerId(surviving.getCustomerId());
        merge.setMergedCustomerId(source.getCustomerId());
        merge.setMergedByUserId(TenantContext.requireUserId());
        mergeRepository.save(merge);
        return surviving;
    }

    private IdentityConflictDocument openConflict(String tenantId, Set<String> customerIds, Map<IdentityType, String> identities) {
        IdentityConflictDocument conflict = new IdentityConflictDocument();
        conflict.setTenantId(tenantId);
        conflict.setCustomerIds(new ArrayList<>(customerIds));
        conflict.setIncomingIdentities(identityResolver.asStoredMap(identities));
        conflict.setStatus(ConflictStatus.OPEN);
        conflict = conflictRepository.save(conflict);
        auditService.recordCurrent("IDENTITY_CONFLICT_OPENED", "identity_conflict", conflict.getId(), Map.of("customerIds", conflict.getCustomerIds()));
        return conflict;
    }

    private void attachIdentities(String tenantId, String customerId, Map<IdentityType, String> identities) {
        identities.forEach((type, value) -> {
            CustomerIdentityDocument existing = identityRepository.findByTenantIdAndTypeAndValue(tenantId, type, value).orElse(null);
            if (existing == null) {
                CustomerIdentityDocument identity = new CustomerIdentityDocument();
                identity.setTenantId(tenantId);
                identity.setCustomerId(customerId);
                identity.setType(type);
                identity.setValue(value);
                identityRepository.save(identity);
                return;
            }
            String owner = identityResolver.activeCustomerId(tenantId, existing.getCustomerId());
            if (owner == null) {
                existing.setCustomerId(customerId);
                identityRepository.save(existing);
                return;
            }
            if (!owner.equals(customerId)) {
                throw ApiException.conflict("Identity " + type + " is already bound to another customer");
            }
        });
    }

    private void applyProfileFields(CustomerProfileDocument profile, UpsertCustomerRequest request, Map<IdentityType, String> identities) {
        applyIdentityFields(profile, identities);
        if (request.firstName() != null) {
            profile.setFirstName(blankToNull(request.firstName()));
        }
        if (request.lastName() != null) {
            profile.setLastName(blankToNull(request.lastName()));
        }
        if (request.gender() != null) {
            profile.setGender(blankToNull(request.gender()));
        }
        if (request.dateOfBirth() != null) {
            profile.setDateOfBirth(request.dateOfBirth());
        }
        if (request.country() != null) {
            profile.setCountry(blankToNull(request.country()));
        }
        if (request.city() != null) {
            profile.setCity(blankToNull(request.city()));
        }
        if (request.language() != null) {
            profile.setLanguage(blankToNull(request.language()));
        }
        if (request.customAttributes() != null) {
            Map<String, Object> merged = profile.getCustomAttributes() == null
                    ? new LinkedHashMap<>()
                    : new LinkedHashMap<>(profile.getCustomAttributes());
            merged.putAll(request.customAttributes());
            profile.setCustomAttributes(merged);
        }
        profile.setLastActiveAt(Instant.now());
    }

    private void applyIdentityFields(CustomerProfileDocument profile, Map<IdentityType, String> identities) {
        if (identities.containsKey(IdentityType.EXTERNAL_ID)) {
            profile.setExternalId(identities.get(IdentityType.EXTERNAL_ID));
        }
        if (identities.containsKey(IdentityType.EMAIL)) {
            profile.setEmail(identities.get(IdentityType.EMAIL));
        }
        if (identities.containsKey(IdentityType.PHONE)) {
            profile.setPhone(identities.get(IdentityType.PHONE));
        }
    }

    private void copyMissingFields(CustomerProfileDocument surviving, CustomerProfileDocument source) {
        if (isBlank(surviving.getExternalId())) {
            surviving.setExternalId(source.getExternalId());
        }
        if (isBlank(surviving.getEmail())) {
            surviving.setEmail(source.getEmail());
        }
        if (isBlank(surviving.getPhone())) {
            surviving.setPhone(source.getPhone());
        }
        if (isBlank(surviving.getFirstName())) {
            surviving.setFirstName(source.getFirstName());
        }
        if (isBlank(surviving.getLastName())) {
            surviving.setLastName(source.getLastName());
        }
        if (isBlank(surviving.getGender())) {
            surviving.setGender(source.getGender());
        }
        if (surviving.getDateOfBirth() == null) {
            surviving.setDateOfBirth(source.getDateOfBirth());
        }
        if (isBlank(surviving.getCountry())) {
            surviving.setCountry(source.getCountry());
        }
        if (isBlank(surviving.getCity())) {
            surviving.setCity(source.getCity());
        }
        if (isBlank(surviving.getLanguage())) {
            surviving.setLanguage(source.getLanguage());
        }
        Map<String, Object> merged = surviving.getCustomAttributes() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(surviving.getCustomAttributes());
        if (source.getCustomAttributes() != null) {
            source.getCustomAttributes().forEach(merged::putIfAbsent);
        }
        surviving.setCustomAttributes(merged);
    }

    private Query activeProfileQuery(String tenantId, String query) {
        Query mongoQuery = new Query();
        mongoQuery.addCriteria(Criteria.where("tenantId").is(tenantId).and("status").is(ProfileStatus.ACTIVE));
        if (query != null && !query.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(query.trim()), Pattern.CASE_INSENSITIVE);
            mongoQuery.addCriteria(new Criteria().orOperator(
                    Criteria.where("customerId").regex(pattern),
                    Criteria.where("externalId").regex(pattern),
                    Criteria.where("email").regex(pattern),
                    Criteria.where("phone").regex(pattern),
                    Criteria.where("firstName").regex(pattern),
                    Criteria.where("lastName").regex(pattern)
            ));
        }
        return mongoQuery;
    }

    private CustomerProfileDocument requireActive(String tenantId, String customerId) {
        CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(tenantId, customerId)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        if (profile.getStatus() != ProfileStatus.ACTIVE) {
            throw ApiException.notFound("Customer not found");
        }
        return profile;
    }

    private String normalizeCustomerId(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            return null;
        }
        String trimmed = customerId.trim();
        if (!CUSTOMER_ID.matcher(trimmed).matches()) {
            throw ApiException.badRequest("customerId may contain letters, numbers, dots, underscores, and hyphens");
        }
        return trimmed;
    }

    private Map<IdentityType, String> fromStored(Map<String, String> stored) {
        Map<IdentityType, String> identities = new LinkedHashMap<>();
        if (stored == null) {
            return identities;
        }
        stored.forEach((type, value) -> identities.put(IdentityType.valueOf(type), value));
        return identities;
    }

    private CustomerSummaryResponse toSummary(CustomerProfileDocument profile) {
        return new CustomerSummaryResponse(
                profile.getCustomerId(),
                profile.getExternalId(),
                profile.getEmail(),
                profile.getPhone(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getCountry(),
                profile.getCity(),
                profile.getStatus(),
                profile.getLastActiveAt(),
                profile.getCreatedAt()
        );
    }

    private IdentityConflictResponse toConflict(IdentityConflictDocument conflict) {
        return new IdentityConflictResponse(
                conflict.getId(),
                conflict.getCustomerIds(),
                conflict.getIncomingIdentities(),
                conflict.getStatus(),
                conflict.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
