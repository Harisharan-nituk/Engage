package com.engage.analytics.service;

import com.engage.analytics.dto.CampaignAnalyticsItemResponse;
import com.engage.analytics.dto.CampaignAnalyticsResponse;
import com.engage.analytics.dto.CohortAnalyticsResponse;
import com.engage.analytics.dto.CohortRowResponse;
import com.engage.analytics.dto.CustomerAnalyticsResponse;
import com.engage.analytics.dto.FunnelAnalyticsResponse;
import com.engage.analytics.dto.FunnelStepResponse;
import com.engage.analytics.dto.NamedCountResponse;
import com.engage.analytics.dto.PathAnalyticsResponse;
import com.engage.analytics.dto.PathLinkResponse;
import com.engage.analytics.dto.PathNodeResponse;
import com.engage.analytics.dto.RetentionAnalyticsResponse;
import com.engage.campaign.document.CampaignDocument;
import com.engage.campaign.enums.CampaignStatus;
import com.engage.campaign.repository.CampaignAudienceRepository;
import com.engage.campaign.repository.CampaignRepository;
import com.engage.common.exception.ApiException;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.enums.DeliveryStatus;
import com.engage.delivery.repository.DeliveryLogRepository;
import com.engage.tracking.enums.EngagementKind;
import com.engage.tracking.repository.MessageEngagementRepository;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.segment.document.SegmentMembershipDocument;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.engage.segment.repository.SegmentRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class AnalyticsService {

    private static final DateTimeFormatter COHORT = DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneOffset.UTC);

    private final CustomerProfileRepository profileRepository;
    private final CustomerEventRepository eventRepository;
    private final CampaignRepository campaignRepository;
    private final SegmentRepository segmentRepository;
    private final SegmentMembershipRepository membershipRepository;
    private final DeliveryLogRepository deliveryLogRepository;
    private final MessageEngagementRepository engagementRepository;
    private final CampaignAudienceRepository audienceRepository;

    public AnalyticsService(
            CustomerProfileRepository profileRepository,
            CustomerEventRepository eventRepository,
            CampaignRepository campaignRepository,
            SegmentRepository segmentRepository,
            SegmentMembershipRepository membershipRepository,
            DeliveryLogRepository deliveryLogRepository,
            MessageEngagementRepository engagementRepository,
            CampaignAudienceRepository audienceRepository
    ) {
        this.profileRepository = profileRepository;
        this.eventRepository = eventRepository;
        this.campaignRepository = campaignRepository;
        this.segmentRepository = segmentRepository;
        this.membershipRepository = membershipRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.engagementRepository = engagementRepository;
        this.audienceRepository = audienceRepository;
    }

    public CustomerAnalyticsResponse customers() {
        String tenantId = TenantContext.requireTenantId();
        List<CustomerEventDocument> events = tenantEvents(tenantId);
        Map<String, NamedCountAccumulator> counts = new LinkedHashMap<>();
        Set<String> customersWithEvents = new HashSet<>();
        for (CustomerEventDocument event : events) {
            NamedCountAccumulator accumulator = counts.computeIfAbsent(event.getEventName(), key -> new NamedCountAccumulator());
            accumulator.count++;
            if (event.getCustomerId() != null) {
                accumulator.customers.add(event.getCustomerId());
                customersWithEvents.add(event.getCustomerId());
            }
        }
        List<NamedCountResponse> eventCounts = counts.entrySet().stream()
                .sorted(Map.Entry.<String, NamedCountAccumulator>comparingByValue(Comparator.comparingLong(item -> item.count)).reversed())
                .map(entry -> new NamedCountResponse(entry.getKey(), entry.getValue().count, entry.getValue().customers.size()))
                .toList();
        return new CustomerAnalyticsResponse(
                profileRepository.countByTenantIdAndStatus(tenantId, ProfileStatus.ACTIVE),
                events.size(),
                customersWithEvents.size(),
                eventCounts
        );
    }

    public CampaignAnalyticsResponse campaigns() {
        String tenantId = TenantContext.requireTenantId();
        List<CampaignDocument> campaigns = campaignRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId);
        long publishedAudience = campaigns.stream()
                .filter(campaign -> campaign.getStatus() == CampaignStatus.PUBLISHED)
                .mapToLong(CampaignDocument::getAudienceCount)
                .sum();
        long deliveryAttempted = campaigns.stream().filter(CampaignDocument::isDeliveryAttempted).count();
        List<CampaignAnalyticsItemResponse> items = campaigns.stream()
                .map(campaign -> campaignItem(tenantId, campaign))
                .toList();
        return new CampaignAnalyticsResponse(
                campaigns.size(),
                campaignRepository.countByTenantIdAndStatus(tenantId, CampaignStatus.PUBLISHED),
                publishedAudience,
                deliveryAttempted,
                items.stream().mapToLong(CampaignAnalyticsItemResponse::sent).sum(),
                items.stream().mapToLong(CampaignAnalyticsItemResponse::opens).sum(),
                items.stream().mapToLong(CampaignAnalyticsItemResponse::clicks).sum(),
                items.stream().mapToLong(CampaignAnalyticsItemResponse::conversions).sum(),
                items
        );
    }

    private CampaignAnalyticsItemResponse campaignItem(String tenantId, CampaignDocument campaign) {
        long sent = deliveryLogRepository.countByTenantIdAndSourceTypeAndSourceIdAndStatus(
                tenantId, DeliverySourceType.CAMPAIGN, campaign.getCampaignId(), DeliveryStatus.SENT);
        long failed = deliveryLogRepository.countByTenantIdAndSourceTypeAndSourceIdAndStatus(
                tenantId, DeliverySourceType.CAMPAIGN, campaign.getCampaignId(), DeliveryStatus.FAILED);
        long skipped = deliveryLogRepository.countByTenantIdAndSourceTypeAndSourceIdAndStatus(
                tenantId, DeliverySourceType.CAMPAIGN, campaign.getCampaignId(), DeliveryStatus.SKIPPED);
        long opens = engagementRepository.countByTenantIdAndSourceTypeAndSourceIdAndKind(
                tenantId, DeliverySourceType.CAMPAIGN, campaign.getCampaignId(), EngagementKind.OPEN);
        long clicks = engagementRepository.countByTenantIdAndSourceTypeAndSourceIdAndKind(
                tenantId, DeliverySourceType.CAMPAIGN, campaign.getCampaignId(), EngagementKind.CLICK);
        long unsubscribes = engagementRepository.countByTenantIdAndSourceTypeAndSourceIdAndKind(
                tenantId, DeliverySourceType.CAMPAIGN, campaign.getCampaignId(), EngagementKind.UNSUBSCRIBE);
        return new CampaignAnalyticsItemResponse(
                campaign.getCampaignId(),
                campaign.getName(),
                campaign.getChannel().name(),
                campaign.getStatus().name(),
                campaign.getAudienceCount(),
                campaign.isDeliveryAttempted(),
                sent,
                failed,
                skipped,
                opens,
                clicks,
                unsubscribes,
                conversions(tenantId, campaign)
        );
    }

    private long conversions(String tenantId, CampaignDocument campaign) {
        if (campaign.getConversionEventName() == null || campaign.getPublishedAt() == null) {
            return 0;
        }
        int windowHours = campaign.getConversionWindowHours() == null ? 72 : campaign.getConversionWindowHours();
        Instant until = campaign.getPublishedAt().plus(windowHours, ChronoUnit.HOURS);
        Set<String> audience = audienceRepository.findByTenantIdAndCampaignId(tenantId, campaign.getCampaignId()).stream()
                .map(item -> item.getCustomerId())
                .collect(java.util.stream.Collectors.toSet());
        Set<String> converted = new HashSet<>();
        for (CustomerEventDocument event : eventRepository.findByTenantId(tenantId)) {
            if (event.getCustomerId() == null || !audience.contains(event.getCustomerId())) {
                continue;
            }
            if (!campaign.getConversionEventName().equals(event.getEventName()) || event.getOccurredAt() == null) {
                continue;
            }
            if (!event.getOccurredAt().isBefore(campaign.getPublishedAt()) && !event.getOccurredAt().isAfter(until)) {
                converted.add(event.getCustomerId());
            }
        }
        return converted.size();
    }

    public FunnelAnalyticsResponse funnel(List<String> steps) {
        if (steps == null || steps.size() < 2) {
            throw ApiException.badRequest("A funnel needs at least two event names");
        }
        List<String> normalized = steps.stream().map(String::trim).filter(step -> !step.isBlank()).toList();
        if (normalized.size() < 2) {
            throw ApiException.badRequest("A funnel needs at least two event names");
        }
        Map<String, List<CustomerEventDocument>> byCustomer = eventsByCustomer(TenantContext.requireTenantId());
        Map<String, Instant> lastMatchedByCustomer = new HashMap<>();
        List<FunnelStepResponse> result = new ArrayList<>();
        Set<String> remaining = new HashSet<>(byCustomer.keySet());
        for (int index = 0; index < normalized.size(); index++) {
            String eventName = normalized.get(index);
            Set<String> matched = new HashSet<>();
            for (String customerId : remaining) {
                Instant after = index == 0 ? Instant.EPOCH : lastMatchedByCustomer.getOrDefault(customerId, Instant.EPOCH);
                Instant occurred = byCustomer.get(customerId).stream()
                        .filter(event -> eventName.equals(event.getEventName()) && !event.getOccurredAt().isBefore(after))
                        .map(CustomerEventDocument::getOccurredAt)
                        .min(Instant::compareTo)
                        .orElse(null);
                if (occurred != null) {
                    lastMatchedByCustomer.put(customerId, occurred);
                    matched.add(customerId);
                }
            }
            remaining = matched;
            result.add(new FunnelStepResponse(eventName, matched.size()));
        }
        return new FunnelAnalyticsResponse(result);
    }

    public CohortAnalyticsResponse cohorts() {
        String tenantId = TenantContext.requireTenantId();
        List<CustomerProfileDocument> profiles = profileRepository.findByTenantIdAndStatus(tenantId, ProfileStatus.ACTIVE);
        Map<String, List<CustomerEventDocument>> byCustomer = eventsByCustomer(tenantId);
        Map<String, CohortAccumulator> cohorts = new TreeMap<>();
        for (CustomerProfileDocument profile : profiles) {
            Instant stamp = profile.getRegistrationDate() != null ? profile.getRegistrationDate() : profile.getCreatedAt();
            if (stamp == null) {
                continue;
            }
            String cohort = COHORT.format(stamp);
            CohortAccumulator accumulator = cohorts.computeIfAbsent(cohort, key -> new CohortAccumulator());
            accumulator.customers++;
            List<CustomerEventDocument> events = byCustomer.getOrDefault(profile.getCustomerId(), List.of());
            if (!events.isEmpty()) {
                accumulator.customersWithEvents++;
                accumulator.storedEvents += events.size();
            }
        }
        return new CohortAnalyticsResponse(cohorts.entrySet().stream()
                .map(entry -> new CohortRowResponse(
                        entry.getKey(),
                        entry.getValue().customers,
                        entry.getValue().customersWithEvents,
                        entry.getValue().storedEvents
                ))
                .toList());
    }

    public RetentionAnalyticsResponse retention(int days) {
        int window = Math.max(days, 1);
        Map<String, List<CustomerEventDocument>> byCustomer = eventsByCustomer(TenantContext.requireTenantId());
        Instant cutoff = Instant.now().minus(window, ChronoUnit.DAYS);
        long eligible = 0;
        long retained = 0;
        for (List<CustomerEventDocument> events : byCustomer.values()) {
            Instant first = events.stream().map(CustomerEventDocument::getOccurredAt).min(Instant::compareTo).orElse(null);
            if (first == null || first.isAfter(cutoff)) {
                continue;
            }
            eligible++;
            Instant threshold = first.plus(window, ChronoUnit.DAYS);
            boolean returned = events.stream().anyMatch(event -> !event.getOccurredAt().isBefore(threshold));
            if (returned) {
                retained++;
            }
        }
        return new RetentionAnalyticsResponse(window, eligible, retained);
    }

    public PathAnalyticsResponse paths(
            String eventName,
            String direction,
            int steps,
            int windowHours,
            boolean collapseRepeats,
            String excludeEvents,
            String segmentId,
            Instant from,
            Instant to
    ) {
        if (eventName == null || eventName.isBlank()) {
            throw ApiException.badRequest("A path analysis needs a starting or ending event");
        }
        String anchor = eventName.trim();
        String pathDirection = direction == null || direction.isBlank() ? "FORWARD" : direction.trim().toUpperCase();
        if (!pathDirection.equals("FORWARD") && !pathDirection.equals("REVERSE")) {
            throw ApiException.badRequest("Direction must be FORWARD or REVERSE");
        }
        int pathSteps = Math.min(Math.max(steps, 1), 15);
        int window = Math.min(Math.max(windowHours, 1), 24 * 30);
        Set<String> excluded = excludeEvents == null || excludeEvents.isBlank()
                ? Set.of()
                : Arrays.stream(excludeEvents.split(",")).map(String::trim).filter(item -> !item.isBlank()).collect(java.util.stream.Collectors.toSet());
        String tenantId = TenantContext.requireTenantId();
        Set<String> allowedCustomers = segmentCustomers(tenantId, segmentId);
        Map<String, List<CustomerEventDocument>> byCustomer = eventsByCustomer(tenantId);
        Map<String, PathNodeAccumulator> nodes = new LinkedHashMap<>();
        Map<String, Long> links = new LinkedHashMap<>();
        long startingCustomers = 0;
        for (Map.Entry<String, List<CustomerEventDocument>> entry : byCustomer.entrySet()) {
            if (allowedCustomers != null && !allowedCustomers.contains(entry.getKey())) {
                continue;
            }
            List<String> sequence = pathSequence(entry.getValue(), anchor, pathDirection, pathSteps, window, collapseRepeats, excluded, from, to);
            if (sequence.isEmpty()) {
                continue;
            }
            startingCustomers++;
            for (int index = 0; index < sequence.size(); index++) {
                String name = sequence.get(index);
                addNode(nodes, index, name, "Drop off".equals(name), "Entry".equals(name));
                if (index > 0) {
                    addLink(links, nodeId(index - 1, sequence.get(index - 1)), nodeId(index, name));
                }
            }
            if (pathDirection.equals("FORWARD") && sequence.size() < pathSteps + 1) {
                int dropStep = sequence.size();
                addNode(nodes, dropStep, "Drop off", true, false);
                addLink(links, nodeId(sequence.size() - 1, sequence.get(sequence.size() - 1)), nodeId(dropStep, "Drop off"));
            }
        }
        List<PathNodeResponse> nodeResponses = nodes.values().stream()
                .sorted(Comparator.comparingInt((PathNodeAccumulator node) -> node.step).thenComparing(node -> node.eventName))
                .map(node -> new PathNodeResponse(node.id, node.step, node.eventName, node.customers, node.dropOff, node.entry))
                .toList();
        List<PathLinkResponse> linkResponses = links.entrySet().stream()
                .map(entry -> {
                    String[] parts = entry.getKey().split("\\|", 2);
                    return new PathLinkResponse(parts[0], parts[1], entry.getValue());
                })
                .toList();
        return new PathAnalyticsResponse(pathDirection, anchor, pathSteps, window, collapseRepeats, startingCustomers, nodeResponses, linkResponses);
    }

    private List<String> pathSequence(
            List<CustomerEventDocument> events,
            String anchor,
            String direction,
            int steps,
            int windowHours,
            boolean collapseRepeats,
            Set<String> excluded,
            Instant from,
            Instant to
    ) {
        List<CustomerEventDocument> inRange = events.stream()
                .filter(event -> from == null || !event.getOccurredAt().isBefore(from))
                .filter(event -> to == null || !event.getOccurredAt().isAfter(to))
                .toList();
        if (direction.equals("FORWARD")) {
            int start = -1;
            for (int index = 0; index < inRange.size(); index++) {
                if (anchor.equals(inRange.get(index).getEventName())) {
                    start = index;
                    break;
                }
            }
            if (start < 0) {
                return List.of();
            }
            Instant windowEnd = inRange.get(start).getOccurredAt().plus(windowHours, ChronoUnit.HOURS);
            List<String> sequence = new ArrayList<>();
            sequence.add(anchor);
            for (int index = start + 1; index < inRange.size() && sequence.size() < steps + 1; index++) {
                CustomerEventDocument event = inRange.get(index);
                if (event.getOccurredAt().isAfter(windowEnd)) {
                    break;
                }
                if (excluded.contains(event.getEventName())) {
                    continue;
                }
                if (collapseRepeats && event.getEventName().equals(sequence.get(sequence.size() - 1))) {
                    continue;
                }
                sequence.add(event.getEventName());
            }
            return sequence;
        }
        int end = -1;
        for (int index = inRange.size() - 1; index >= 0; index--) {
            if (anchor.equals(inRange.get(index).getEventName())) {
                end = index;
                break;
            }
        }
        if (end < 0) {
            return List.of();
        }
        Instant windowStart = inRange.get(end).getOccurredAt().minus(windowHours, ChronoUnit.HOURS);
        List<String> reversed = new ArrayList<>();
        reversed.add(anchor);
        for (int index = end - 1; index >= 0 && reversed.size() < steps + 1; index--) {
            CustomerEventDocument event = inRange.get(index);
            if (event.getOccurredAt().isBefore(windowStart)) {
                break;
            }
            if (excluded.contains(event.getEventName())) {
                continue;
            }
            if (collapseRepeats && event.getEventName().equals(reversed.get(reversed.size() - 1))) {
                continue;
            }
            reversed.add(event.getEventName());
        }
        List<String> sequence = new ArrayList<>(reversed);
        java.util.Collections.reverse(sequence);
        if (sequence.size() < steps + 1) {
            sequence.add(0, "Entry");
        }
        return sequence;
    }

    private Set<String> segmentCustomers(String tenantId, String segmentId) {
        if (segmentId == null || segmentId.isBlank()) {
            return null;
        }
        segmentRepository.findByTenantIdAndSegmentId(tenantId, segmentId)
                .orElseThrow(() -> ApiException.badRequest("Segment was not found"));
        return membershipRepository.findByTenantIdAndSegmentId(tenantId, segmentId).stream()
                .map(SegmentMembershipDocument::getCustomerId)
                .collect(java.util.stream.Collectors.toSet());
    }

    private void addNode(Map<String, PathNodeAccumulator> nodes, int step, String eventName, boolean dropOff, boolean entry) {
        String id = nodeId(step, eventName);
        PathNodeAccumulator node = nodes.computeIfAbsent(id, key -> new PathNodeAccumulator(id, step, eventName, dropOff, entry));
        node.customers++;
    }

    private void addLink(Map<String, Long> links, String source, String target) {
        links.merge(source + "|" + target, 1L, Long::sum);
    }

    private String nodeId(int step, String eventName) {
        return step + ":" + eventName;
    }

    private List<CustomerEventDocument> tenantEvents(String tenantId) {
        return eventRepository.findByTenantId(tenantId);
    }

    private Map<String, List<CustomerEventDocument>> eventsByCustomer(String tenantId) {
        Map<String, List<CustomerEventDocument>> byCustomer = new HashMap<>();
        for (CustomerEventDocument event : tenantEvents(tenantId)) {
            if (event.getCustomerId() == null || event.getOccurredAt() == null || event.getEventName() == null) {
                continue;
            }
            byCustomer.computeIfAbsent(event.getCustomerId(), key -> new ArrayList<>()).add(event);
        }
        byCustomer.values().forEach(events -> events.sort(Comparator.comparing(CustomerEventDocument::getOccurredAt)));
        return byCustomer;
    }

    private static final class NamedCountAccumulator {
        private long count;
        private final Set<String> customers = new HashSet<>();
    }

    private static final class CohortAccumulator {
        private long customers;
        private long customersWithEvents;
        private long storedEvents;
    }

    private static final class PathNodeAccumulator {
        private final String id;
        private final int step;
        private final String eventName;
        private final boolean dropOff;
        private final boolean entry;
        private long customers;

        private PathNodeAccumulator(String id, int step, String eventName, boolean dropOff, boolean entry) {
            this.id = id;
            this.step = step;
            this.eventName = eventName;
            this.dropOff = dropOff;
            this.entry = entry;
        }
    }
}
