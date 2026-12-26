package com.engage.segment.service;

import com.engage.audit.service.AuditService;
import com.engage.common.api.PageResponse;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.segment.document.SegmentDocument;
import com.engage.segment.document.SegmentMembershipDocument;
import com.engage.segment.document.SegmentRule;
import com.engage.segment.dto.CreateSegmentRequest;
import com.engage.segment.dto.SegmentMemberResponse;
import com.engage.segment.dto.SegmentOverviewResponse;
import com.engage.segment.dto.SegmentResponse;
import com.engage.segment.dto.SegmentRuleRequest;
import com.engage.segment.enums.SegmentMatch;
import com.engage.segment.enums.SegmentStatus;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.engage.segment.repository.SegmentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class SegmentService {

    private static final Set<String> PROFILE_FIELDS = Set.of(
            "email", "phone", "externalId", "firstName", "lastName", "city", "country", "language", "gender"
    );
    private static final Set<String> PROFILE_OPERATORS = Set.of("EQUALS", "CONTAINS", "EXISTS", "NOT_EXISTS");
    private static final Set<String> EVENT_OPERATORS = Set.of("PERFORMED", "NOT_PERFORMED");

    private final SegmentRepository segmentRepository;
    private final SegmentMembershipRepository membershipRepository;
    private final CustomerProfileRepository profileRepository;
    private final SegmentEvaluator evaluator;
    private final AuditService auditService;

    public SegmentService(
            SegmentRepository segmentRepository,
            SegmentMembershipRepository membershipRepository,
            CustomerProfileRepository profileRepository,
            SegmentEvaluator evaluator,
            AuditService auditService
    ) {
        this.segmentRepository = segmentRepository;
        this.membershipRepository = membershipRepository;
        this.profileRepository = profileRepository;
        this.evaluator = evaluator;
        this.auditService = auditService;
    }

    public List<SegmentResponse> list() {
        return segmentRepository.findByTenantIdAndStatusOrderByUpdatedAtDesc(
                        TenantContext.requireTenantId(),
                        SegmentStatus.ACTIVE
                ).stream()
                .map(this::toResponse)
                .toList();
    }

    public SegmentOverviewResponse overview() {
        return new SegmentOverviewResponse(
                segmentRepository.countByTenantIdAndStatus(TenantContext.requireTenantId(), SegmentStatus.ACTIVE)
        );
    }

    public SegmentResponse create(CreateSegmentRequest request) {
        String tenantId = TenantContext.requireTenantId();
        SegmentDocument segment = new SegmentDocument();
        segment.setTenantId(tenantId);
        segment.setSegmentId("seg_" + UUID.randomUUID().toString().replace("-", ""));
        segment.setName(request.name().trim());
        segment.setDescription(blankToNull(request.description()));
        segment.setStatus(SegmentStatus.ACTIVE);
        segment.setMatch(parseMatch(request.match()));
        segment.setRules(toRules(request.rules()));
        segment = segmentRepository.save(segment);
        evaluate(segment);
        auditService.recordCurrent("SEGMENT_CREATED", "segment", segment.getSegmentId(), Map.of("name", segment.getName()));
        return toResponse(require(segment.getSegmentId()));
    }

    public SegmentResponse get(String segmentId) {
        return toResponse(require(segmentId));
    }

    public SegmentResponse evaluate(String segmentId) {
        SegmentDocument segment = require(segmentId);
        evaluate(segment);
        auditService.recordCurrent("SEGMENT_EVALUATED", "segment", segment.getSegmentId(), Map.of("memberCount", segment.getMemberCount()));
        return toResponse(require(segmentId));
    }

    public PageResponse<SegmentMemberResponse> members(String segmentId, int page, int size) {
        SegmentDocument segment = require(segmentId);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<SegmentMembershipDocument> result = membershipRepository.findByTenantIdAndSegmentId(
                segment.getTenantId(),
                segment.getSegmentId(),
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "customerId"))
        );
        List<SegmentMemberResponse> items = result.getContent().stream()
                .map(membership -> toMember(segment.getTenantId(), membership.getCustomerId()))
                .toList();
        return PageResponse.of(items, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    public void archive(String segmentId) {
        SegmentDocument segment = require(segmentId);
        segment.setStatus(SegmentStatus.ARCHIVED);
        segmentRepository.save(segment);
        membershipRepository.deleteByTenantIdAndSegmentId(segment.getTenantId(), segment.getSegmentId());
        auditService.recordCurrent("SEGMENT_ARCHIVED", "segment", segment.getSegmentId(), Map.of());
    }

    public void refreshCustomer(String tenantId, String customerId) {
        CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(tenantId, customerId).orElse(null);
        if (profile == null || profile.getStatus() != ProfileStatus.ACTIVE) {
            membershipRepository.deleteByTenantIdAndCustomerId(tenantId, customerId);
            return;
        }
        for (SegmentDocument segment : segmentRepository.findByTenantIdAndStatusOrderByUpdatedAtDesc(tenantId, SegmentStatus.ACTIVE)) {
            boolean matches = evaluator.matches(segment, profile);
            var existing = membershipRepository.findByTenantIdAndSegmentIdAndCustomerId(tenantId, segment.getSegmentId(), customerId);
            if (matches && existing.isEmpty()) {
                saveMembership(segment, customerId);
            } else if (!matches) {
                existing.ifPresent(membershipRepository::delete);
            }
            segment.setMemberCount(membershipRepository.countByTenantIdAndSegmentId(tenantId, segment.getSegmentId()));
            segmentRepository.save(segment);
        }
    }

    public List<String> membershipNames(String tenantId, String customerId) {
        return membershipRepository.findByTenantIdAndCustomerId(tenantId, customerId).stream()
                .map(SegmentMembershipDocument::getSegmentName)
                .toList();
    }

    private void evaluate(SegmentDocument segment) {
        membershipRepository.deleteByTenantIdAndSegmentId(segment.getTenantId(), segment.getSegmentId());
        long count = 0;
        for (CustomerProfileDocument profile : profileRepository.findByTenantIdAndStatus(segment.getTenantId(), ProfileStatus.ACTIVE)) {
            if (evaluator.matches(segment, profile)) {
                saveMembership(segment, profile.getCustomerId());
                count++;
            }
        }
        segment.setMemberCount(count);
        segment.setLastEvaluatedAt(Instant.now());
        segmentRepository.save(segment);
    }

    private void saveMembership(SegmentDocument segment, String customerId) {
        SegmentMembershipDocument membership = new SegmentMembershipDocument();
        membership.setTenantId(segment.getTenantId());
        membership.setSegmentId(segment.getSegmentId());
        membership.setSegmentName(segment.getName());
        membership.setCustomerId(customerId);
        membershipRepository.save(membership);
    }

    private SegmentDocument require(String segmentId) {
        return segmentRepository.findByTenantIdAndSegmentId(TenantContext.requireTenantId(), segmentId)
                .filter(segment -> segment.getStatus() == SegmentStatus.ACTIVE)
                .orElseThrow(() -> ApiException.notFound("Segment not found"));
    }

    private List<SegmentRule> toRules(List<SegmentRuleRequest> requests) {
        List<SegmentRule> rules = new ArrayList<>();
        for (SegmentRuleRequest request : requests) {
            String type = request.type().trim().toUpperCase(Locale.ROOT);
            String operator = request.operator().trim().toUpperCase(Locale.ROOT);
            String field = request.field().trim();
            if ("PROFILE".equals(type)) {
                if (!PROFILE_FIELDS.contains(field) && !field.startsWith("custom.")) {
                    throw ApiException.badRequest("Unsupported profile field: " + field);
                }
                if (!PROFILE_OPERATORS.contains(operator)) {
                    throw ApiException.badRequest("Profile operator must be EQUALS, CONTAINS, EXISTS, or NOT_EXISTS");
                }
                if (("EQUALS".equals(operator) || "CONTAINS".equals(operator)) && (request.value() == null || request.value().isBlank())) {
                    throw ApiException.badRequest("value is required for " + operator);
                }
            } else if ("EVENT".equals(type)) {
                if (!EVENT_OPERATORS.contains(operator)) {
                    throw ApiException.badRequest("Event operator must be PERFORMED or NOT_PERFORMED");
                }
            } else {
                throw ApiException.badRequest("Rule type must be PROFILE or EVENT");
            }
            SegmentRule rule = new SegmentRule();
            rule.setType(type);
            rule.setField(field);
            rule.setOperator(operator);
            rule.setValue(blankToNull(request.value()));
            rule.setWithinDays(request.withinDays());
            rule.setMinCount(request.minCount());
            rules.add(rule);
        }
        return rules;
    }

    private SegmentMatch parseMatch(String match) {
        try {
            return SegmentMatch.valueOf(match.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw ApiException.badRequest("match must be ALL or ANY");
        }
    }

    private SegmentMemberResponse toMember(String tenantId, String customerId) {
        CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(tenantId, customerId).orElse(null);
        return new SegmentMemberResponse(
                customerId,
                profile == null ? null : profile.getEmail(),
                profile == null ? null : profile.getPhone(),
                profile == null ? null : profile.getFirstName(),
                profile == null ? null : profile.getLastName(),
                profile == null ? null : profile.getCity()
        );
    }

    private SegmentResponse toResponse(SegmentDocument segment) {
        return new SegmentResponse(
                segment.getSegmentId(),
                segment.getName(),
                segment.getDescription(),
                segment.getStatus(),
                segment.getMatch(),
                segment.getRules(),
                segment.getMemberCount(),
                segment.getLastEvaluatedAt(),
                segment.getCreatedAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
