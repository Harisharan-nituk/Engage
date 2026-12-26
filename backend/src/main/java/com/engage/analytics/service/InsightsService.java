package com.engage.analytics.service;

import com.engage.analytics.document.SavedDashboardDocument;
import com.engage.analytics.dto.DashboardResponse;
import com.engage.analytics.dto.NamedCountResponse;
import com.engage.analytics.dto.PredictionResponse;
import com.engage.analytics.dto.ReachabilityResponse;
import com.engage.analytics.dto.RfmAnalyticsResponse;
import com.engage.analytics.dto.RfmCustomerResponse;
import com.engage.analytics.dto.SaveDashboardRequest;
import com.engage.analytics.dto.SourceAnalyticsResponse;
import com.engage.analytics.repository.SavedDashboardRepository;
import com.engage.audit.service.AuditService;
import com.engage.campaign.enums.CampaignChannel;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.consent.enums.ConsentStatus;
import com.engage.consent.repository.ConsentRepository;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.delivery.enums.DeliveryStatus;
import com.engage.delivery.repository.DeliveryLogRepository;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.journey.document.JourneyDocument;
import com.engage.journey.document.JourneyEnrollmentDocument;
import com.engage.journey.enums.EnrollmentStatus;
import com.engage.journey.repository.JourneyEnrollmentRepository;
import com.engage.journey.repository.JourneyRepository;
import com.engage.tracking.document.MessageEngagementDocument;
import com.engage.tracking.enums.EngagementKind;
import com.engage.tracking.repository.MessageEngagementRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class InsightsService {

    private final CustomerProfileRepository profileRepository;
    private final CustomerEventRepository eventRepository;
    private final DeliveryLogRepository deliveryLogRepository;
    private final MessageEngagementRepository engagementRepository;
    private final ConsentRepository consentRepository;
    private final SavedDashboardRepository dashboardRepository;
    private final JourneyRepository journeyRepository;
    private final JourneyEnrollmentRepository enrollmentRepository;
    private final AuditService auditService;

    public InsightsService(
            CustomerProfileRepository profileRepository,
            CustomerEventRepository eventRepository,
            DeliveryLogRepository deliveryLogRepository,
            MessageEngagementRepository engagementRepository,
            ConsentRepository consentRepository,
            SavedDashboardRepository dashboardRepository,
            JourneyRepository journeyRepository,
            JourneyEnrollmentRepository enrollmentRepository,
            AuditService auditService
    ) {
        this.profileRepository = profileRepository;
        this.eventRepository = eventRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.engagementRepository = engagementRepository;
        this.consentRepository = consentRepository;
        this.dashboardRepository = dashboardRepository;
        this.journeyRepository = journeyRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.auditService = auditService;
    }

    public RfmAnalyticsResponse rfm(String purchaseEventName) {
        String eventName = purchaseEventName == null || purchaseEventName.isBlank() ? "Order Placed" : purchaseEventName.trim();
        String tenantId = TenantContext.requireTenantId();
        Instant now = Instant.now();
        Map<String, List<CustomerEventDocument>> purchases = new HashMap<>();
        for (CustomerEventDocument event : eventRepository.findByTenantId(tenantId)) {
            if (event.getCustomerId() == null || !eventName.equals(event.getEventName()) || event.getOccurredAt() == null) {
                continue;
            }
            purchases.computeIfAbsent(event.getCustomerId(), key -> new ArrayList<>()).add(event);
        }
        List<RfmCustomerResponse> rows = new ArrayList<>();
        for (Map.Entry<String, List<CustomerEventDocument>> entry : purchases.entrySet()) {
            Instant last = entry.getValue().stream().map(CustomerEventDocument::getOccurredAt).max(Comparator.naturalOrder()).orElse(now);
            int recencyDays = (int) ChronoUnit.DAYS.between(last, now);
            int frequency = entry.getValue().size();
            double monetary = entry.getValue().stream().mapToDouble(this::amount).sum();
            rows.add(new RfmCustomerResponse(entry.getKey(), recencyDays, frequency, monetary, 0, 0, 0, ""));
        }
        assignScores(rows);
        Map<String, Long> segments = new LinkedHashMap<>();
        List<RfmCustomerResponse> scored = rows.stream()
                .map(row -> {
                    String segment = rfmSegment(row.recencyScore(), row.frequencyScore(), row.monetaryScore());
                    segments.merge(segment, 1L, Long::sum);
                    return new RfmCustomerResponse(
                            row.customerId(), row.recencyDays(), row.frequency(), row.monetary(),
                            row.recencyScore(), row.frequencyScore(), row.monetaryScore(), segment);
                })
                .sorted(Comparator.comparing(RfmCustomerResponse::segment).thenComparing(RfmCustomerResponse::customerId))
                .toList();
        return new RfmAnalyticsResponse(
                eventName,
                scored.size(),
                segments.entrySet().stream().map(entry -> new NamedCountResponse(entry.getKey(), entry.getValue(), entry.getValue())).toList(),
                scored
        );
    }

    public List<PredictionResponse> predictions() {
        String tenantId = TenantContext.requireTenantId();
        Instant now = Instant.now();
        Map<String, List<CustomerEventDocument>> events = new HashMap<>();
        for (CustomerEventDocument event : eventRepository.findByTenantId(tenantId)) {
            if (event.getCustomerId() == null || event.getOccurredAt() == null) {
                continue;
            }
            events.computeIfAbsent(event.getCustomerId(), key -> new ArrayList<>()).add(event);
        }
        Map<String, Map<Integer, Integer>> hours = new HashMap<>();
        for (Map.Entry<String, List<CustomerEventDocument>> entry : events.entrySet()) {
            Map<Integer, Integer> histogram = new HashMap<>();
            for (CustomerEventDocument event : entry.getValue()) {
                histogram.merge(event.getOccurredAt().atZone(ZoneOffset.UTC).getHour(), 1, Integer::sum);
            }
            hours.put(entry.getKey(), histogram);
        }
        Map<String, Map<String, Integer>> channelEngagement = new HashMap<>();
        for (MessageEngagementDocument engagement : engagementRepository.findByTenantId(tenantId)) {
            if (engagement.getCustomerId() == null || engagement.getChannel() == null) {
                continue;
            }
            channelEngagement.computeIfAbsent(engagement.getCustomerId(), key -> new HashMap<>())
                    .merge(engagement.getChannel().name(), 1, Integer::sum);
        }
        List<PredictionResponse> predictions = new ArrayList<>();
        for (CustomerProfileDocument profile : profileRepository.findByTenantIdAndStatus(tenantId, ProfileStatus.ACTIVE)) {
            List<CustomerEventDocument> customerEvents = events.getOrDefault(profile.getCustomerId(), List.of());
            Instant last = customerEvents.stream().map(CustomerEventDocument::getOccurredAt).max(Comparator.naturalOrder()).orElse(null);
            int daysSince = last == null ? 365 : (int) ChronoUnit.DAYS.between(last, now);
            int churn = Math.min(100, daysSince * 4);
            long purchases = customerEvents.stream().filter(event -> "Order Placed".equals(event.getEventName())).count();
            long views = customerEvents.stream().filter(event -> event.getEventName() != null && event.getEventName().toLowerCase().contains("view")).count();
            int conversion = customerEvents.isEmpty() ? 0 : (int) Math.min(100, Math.round((purchases * 100.0) / Math.max(1, views + purchases)));
            int dormancy = last == null ? 100 : Math.min(100, daysSince * 3);
            Integer bestHour = hours.getOrDefault(profile.getCustomerId(), Map.of()).entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(null);
            String preferred = channelEngagement.getOrDefault(profile.getCustomerId(), Map.of()).entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(null);
            predictions.add(new PredictionResponse(
                    profile.getCustomerId(),
                    churn,
                    conversion,
                    dormancy,
                    bestHour,
                    preferred,
                    "Scores are computed from stored event recency, purchase counts, event hours, and recorded opens or clicks"
            ));
        }
        return predictions;
    }

    public PredictionResponse predictionFor(String customerId) {
        return predictions().stream()
                .filter(item -> customerId.equals(item.customerId()))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
    }

    public ReachabilityResponse reachability() {
        String tenantId = TenantContext.requireTenantId();
        List<CustomerProfileDocument> profiles = profileRepository.findByTenantIdAndStatus(tenantId, ProfileStatus.ACTIVE);
        long email = profiles.stream().filter(profile -> notBlank(profile.getEmail())).count();
        long phone = profiles.stream().filter(profile -> notBlank(profile.getPhone())).count();
        long push = profiles.stream().filter(profile -> notBlank(profile.getPushToken())).count();
        long web = profiles.stream().filter(profile -> notBlank(profile.getWebPushEndpoint())).count();
        return new ReachabilityResponse(
                profiles.size(),
                email,
                phone,
                push,
                web,
                consentRepository.countByTenantIdAndStatus(tenantId, ConsentStatus.OPTED_OUT) >= 0
                        ? countOptOut(tenantId, CampaignChannel.EMAIL) : 0,
                countOptOut(tenantId, CampaignChannel.SMS),
                countOptOut(tenantId, CampaignChannel.PUSH)
        );
    }

    public SourceAnalyticsResponse sources() {
        String tenantId = TenantContext.requireTenantId();
        List<CustomerEventDocument> events = eventRepository.findByTenantId(tenantId);
        Map<String, NamedCountAccumulator> sources = new LinkedHashMap<>();
        Map<String, NamedCountAccumulator> platforms = new LinkedHashMap<>();
        Set<String> sessions = new HashSet<>();
        long uninstalls = 0;
        for (CustomerEventDocument event : events) {
            if (event.getSessionId() != null && !event.getSessionId().isBlank()) {
                sessions.add(event.getSessionId());
            }
            if (event.getEventName() != null && event.getEventName().toLowerCase().contains("uninstall")) {
                uninstalls++;
            }
            accumulate(sources, event.getSource() == null || event.getSource().isBlank() ? "(none)" : event.getSource(), event.getCustomerId());
            accumulate(platforms, event.getPlatform() == null || event.getPlatform().isBlank() ? "(none)" : event.getPlatform(), event.getCustomerId());
        }
        return new SourceAnalyticsResponse(events.size(), sessions.size(), toCounts(sources), toCounts(platforms), uninstalls);
    }

    public List<DashboardResponse> dashboards() {
        return dashboardRepository.findByTenantIdOrderByUpdatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toDashboard)
                .toList();
    }

    public DashboardResponse saveDashboard(SaveDashboardRequest request) {
        String tenantId = TenantContext.requireTenantId();
        SavedDashboardDocument dashboard = new SavedDashboardDocument();
        dashboard.setTenantId(tenantId);
        dashboard.setDashboardId("dsh_" + UUID.randomUUID().toString().replace("-", ""));
        dashboard.setName(request.name().trim());
        dashboard.setWidgets(request.widgets());
        dashboard.setCreatedByUserId(TenantContext.requireUserId());
        dashboard = dashboardRepository.save(dashboard);
        auditService.recordCurrent("DASHBOARD_CREATED", "dashboard", dashboard.getDashboardId(), Map.of("name", dashboard.getName()));
        return toDashboard(dashboard);
    }

    public DashboardResponse dashboard(String dashboardId) {
        return dashboardRepository.findByTenantIdAndDashboardId(TenantContext.requireTenantId(), dashboardId)
                .map(this::toDashboard)
                .orElseThrow(() -> ApiException.notFound("Dashboard not found"));
    }

    private DashboardResponse toDashboard(SavedDashboardDocument dashboard) {
        Map<String, Long> values = new LinkedHashMap<>();
        String tenantId = dashboard.getTenantId();
        for (String widget : dashboard.getWidgets()) {
            values.put(widget, widgetValue(tenantId, widget));
        }
        return new DashboardResponse(dashboard.getDashboardId(), dashboard.getName(), dashboard.getWidgets(), values, dashboard.getUpdatedAt());
    }

    private long widgetValue(String tenantId, String widget) {
        return switch (widget) {
            case "activeProfiles" -> profileRepository.countByTenantIdAndStatus(tenantId, ProfileStatus.ACTIVE);
            case "storedEvents" -> eventRepository.countByTenantId(tenantId);
            case "sentMessages" -> deliveryLogRepository.findByTenantIdAndStatus(tenantId, DeliveryStatus.SENT).size();
            case "opens" -> engagementRepository.findByTenantId(tenantId).stream().filter(item -> item.getKind() != null && item.getKind().name().equals("OPEN")).count();
            case "clicks" -> engagementRepository.findByTenantId(tenantId).stream().filter(item -> item.getKind() != null && item.getKind().name().equals("CLICK")).count();
            default -> 0;
        };
    }

    private long countOptOut(String tenantId, CampaignChannel channel) {
        return consentRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId).stream()
                .filter(item -> item.getChannel() == channel && item.getStatus() == ConsentStatus.OPTED_OUT)
                .count();
    }

    private void assignScores(List<RfmCustomerResponse> rows) {
        if (rows.isEmpty()) {
            return;
        }
        List<RfmCustomerResponse> byRecency = rows.stream().sorted(Comparator.comparingInt(RfmCustomerResponse::recencyDays)).toList();
        List<RfmCustomerResponse> byFrequency = rows.stream().sorted(Comparator.comparingInt(RfmCustomerResponse::frequency).reversed()).toList();
        List<RfmCustomerResponse> byMonetary = rows.stream().sorted(Comparator.comparingDouble(RfmCustomerResponse::monetary).reversed()).toList();
        Map<String, int[]> scores = new HashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            scores.put(byRecency.get(i).customerId(), new int[] {scoreFromRank(i, rows.size()), 0, 0});
        }
        for (int i = 0; i < rows.size(); i++) {
            scores.get(byFrequency.get(i).customerId())[1] = scoreFromRank(i, rows.size());
            scores.get(byMonetary.get(i).customerId())[2] = scoreFromRank(i, rows.size());
        }
        for (int i = 0; i < rows.size(); i++) {
            RfmCustomerResponse row = rows.get(i);
            int[] score = scores.get(row.customerId());
            rows.set(i, new RfmCustomerResponse(row.customerId(), row.recencyDays(), row.frequency(), row.monetary(), score[0], score[1], score[2], ""));
        }
    }

    private int scoreFromRank(int index, int size) {
        if (size == 1) {
            return 5;
        }
        return 5 - Math.min(4, (index * 5) / size);
    }

    private String rfmSegment(int recency, int frequency, int monetary) {
        if (recency >= 4 && frequency >= 4 && monetary >= 4) {
            return "Champions";
        }
        if (recency <= 2 && frequency >= 3) {
            return "At risk";
        }
        if (recency >= 4 && frequency <= 2) {
            return "New";
        }
        if (frequency >= 4) {
            return "Loyal";
        }
        return "Needs attention";
    }

    public Map<String, Object> revenue(String purchaseEventName) {
        String eventName = purchaseEventName == null || purchaseEventName.isBlank() ? "Order Placed" : purchaseEventName.trim();
        String tenantId = TenantContext.requireTenantId();
        double total = 0;
        long orders = 0;
        Set<String> customers = new HashSet<>();
        for (CustomerEventDocument event : eventRepository.findByTenantId(tenantId)) {
            if (!eventName.equals(event.getEventName())) {
                continue;
            }
            orders++;
            total += amount(event);
            if (event.getCustomerId() != null) {
                customers.add(event.getCustomerId());
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("purchaseEventName", eventName);
        result.put("orders", orders);
        result.put("revenue", total);
        result.put("customers", customers.size());
        return result;
    }

    public List<Map<String, Object>> clickMap() {
        String tenantId = TenantContext.requireTenantId();
        Map<String, NamedCountAccumulator> counts = new LinkedHashMap<>();
        for (MessageEngagementDocument engagement : engagementRepository.findByTenantId(tenantId)) {
            if (engagement.getKind() != EngagementKind.CLICK) {
                continue;
            }
            String url = engagement.getDestinationUrl() == null || engagement.getDestinationUrl().isBlank()
                    ? "(no destination)"
                    : engagement.getDestinationUrl();
            accumulate(counts, url, engagement.getCustomerId());
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (NamedCountResponse count : toCounts(counts)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("url", count.name());
            row.put("clicks", count.count());
            row.put("uniqueCustomers", count.uniqueCustomers());
            rows.add(row);
        }
        return rows;
    }

    public List<Map<String, Object>> journeys() {
        String tenantId = TenantContext.requireTenantId();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (JourneyDocument journey : journeyRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId)) {
            long enrolled = 0;
            long completed = 0;
            long waiting = 0;
            long active = 0;
            for (JourneyEnrollmentDocument enrollment : enrollmentRepository.findByTenantIdAndJourneyIdOrderByEnrolledAtDesc(tenantId, journey.getJourneyId())) {
                enrolled++;
                if (enrollment.getStatus() == EnrollmentStatus.COMPLETED) {
                    completed++;
                } else if (enrollment.getStatus() == EnrollmentStatus.WAITING) {
                    waiting++;
                } else {
                    active++;
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("journeyId", journey.getJourneyId());
            row.put("name", journey.getName());
            row.put("status", journey.getStatus() == null ? null : journey.getStatus().name());
            row.put("enrolled", enrolled);
            row.put("completed", completed);
            row.put("waiting", waiting);
            row.put("active", active);
            rows.add(row);
        }
        return rows;
    }

    private double amount(CustomerEventDocument event) {
        if (event.getProperties() == null) {
            return 0;
        }
        Object value = event.getProperties().get("amount");
        if (value == null) {
            value = event.getProperties().get("revenue");
        }
        if (value == null) {
            value = event.getProperties().get("value");
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value != null) {
            try {
                return Double.parseDouble(String.valueOf(value));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private void accumulate(Map<String, NamedCountAccumulator> counts, String name, String customerId) {
        NamedCountAccumulator accumulator = counts.computeIfAbsent(name, key -> new NamedCountAccumulator());
        accumulator.count++;
        if (customerId != null) {
            accumulator.customers.add(customerId);
        }
    }

    private List<NamedCountResponse> toCounts(Map<String, NamedCountAccumulator> counts) {
        return counts.entrySet().stream()
                .map(entry -> new NamedCountResponse(entry.getKey(), entry.getValue().count, entry.getValue().customers.size()))
                .toList();
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static final class NamedCountAccumulator {
        private long count;
        private final Set<String> customers = new HashSet<>();
    }
}
