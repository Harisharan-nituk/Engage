package com.engage.calculated.service;

import com.engage.audit.service.AuditService;
import com.engage.calculated.document.CalculatedAttributeDocument;
import com.engage.calculated.repository.CalculatedAttributeRepository;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.document.CustomAttributeDefinitionDocument;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomAttributeDefinitionRepository;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.repository.CustomerEventRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CalculatedAttributeService {

    private static final Set<String> AGGREGATIONS = Set.of("COUNT", "SUM", "LAST");

    private final CalculatedAttributeRepository calculatedRepository;
    private final CustomAttributeDefinitionRepository definitionRepository;
    private final CustomerProfileRepository profileRepository;
    private final CustomerEventRepository eventRepository;
    private final AuditService auditService;

    public CalculatedAttributeService(
            CalculatedAttributeRepository calculatedRepository,
            CustomAttributeDefinitionRepository definitionRepository,
            CustomerProfileRepository profileRepository,
            CustomerEventRepository eventRepository,
            AuditService auditService
    ) {
        this.calculatedRepository = calculatedRepository;
        this.definitionRepository = definitionRepository;
        this.profileRepository = profileRepository;
        this.eventRepository = eventRepository;
        this.auditService = auditService;
    }

    public List<Map<String, Object>> list() {
        return calculatedRepository.findByTenantIdOrderByKeyAsc(TenantContext.requireTenantId()).stream()
                .map(this::toView)
                .toList();
    }

    public Map<String, Object> save(Map<String, String> request) {
        String tenantId = TenantContext.requireTenantId();
        String key = required(request.get("key"), "key").trim().toLowerCase(Locale.ROOT);
        String eventName = required(request.get("eventName"), "eventName");
        String aggregation = required(request.get("aggregation"), "aggregation").toUpperCase(Locale.ROOT);
        if (!AGGREGATIONS.contains(aggregation)) {
            throw ApiException.badRequest("aggregation must be COUNT, SUM, or LAST");
        }
        CalculatedAttributeDocument definition = calculatedRepository.findByTenantIdAndKey(tenantId, key)
                .orElseGet(CalculatedAttributeDocument::new);
        definition.setTenantId(tenantId);
        definition.setKey(key);
        definition.setLabel(blankTo(request.get("label"), key));
        definition.setEventName(eventName);
        definition.setAggregation(aggregation);
        definition.setProperty(blankToNull(request.get("property")));
        calculatedRepository.save(definition);
        if (definitionRepository.findByTenantIdAndKey(tenantId, key).isEmpty()) {
            CustomAttributeDefinitionDocument custom = new CustomAttributeDefinitionDocument();
            custom.setTenantId(tenantId);
            custom.setKey(key);
            custom.setLabel(definition.getLabel());
            custom.setDataType("NUMBER");
            definitionRepository.save(custom);
        }
        auditService.recordCurrent("CALCULATED_ATTRIBUTE_SAVED", "calculated_attribute", key, Map.of("eventName", eventName));
        return toView(definition);
    }

    public Map<String, Object> recompute(String key) {
        String tenantId = TenantContext.requireTenantId();
        CalculatedAttributeDocument definition = calculatedRepository.findByTenantIdAndKey(tenantId, key)
                .orElseThrow(() -> ApiException.notFound("Calculated attribute not found"));
        int updated = 0;
        for (CustomerProfileDocument profile : profileRepository.findByTenantIdAndStatus(tenantId, ProfileStatus.ACTIVE)) {
            List<CustomerEventDocument> events = eventRepository.findByTenantIdAndCustomerIdAndEventName(
                    tenantId, profile.getCustomerId(), definition.getEventName());
            Object value = aggregate(definition, events);
            Map<String, Object> attributes = profile.getCustomAttributes() == null
                    ? new LinkedHashMap<>()
                    : new LinkedHashMap<>(profile.getCustomAttributes());
            attributes.put(definition.getKey(), value);
            profile.setCustomAttributes(attributes);
            profileRepository.save(profile);
            updated++;
        }
        definition.setLastComputedAt(Instant.now());
        calculatedRepository.save(definition);
        Map<String, Object> result = toView(definition);
        result.put("profilesUpdated", updated);
        return result;
    }

    private Object aggregate(CalculatedAttributeDocument definition, List<CustomerEventDocument> events) {
        return switch (definition.getAggregation()) {
            case "SUM" -> events.stream().mapToDouble(event -> number(event, definition.getProperty())).sum();
            case "LAST" -> events.stream()
                    .map(CustomerEventDocument::getOccurredAt)
                    .filter(time -> time != null)
                    .max(Instant::compareTo)
                    .map(Instant::toString)
                    .orElse(null);
            default -> events.size();
        };
    }

    private double number(CustomerEventDocument event, String property) {
        if (property == null || event.getProperties() == null || event.getProperties().get(property) == null) {
            return 0;
        }
        Object value = event.getProperties().get(property);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private Map<String, Object> toView(CalculatedAttributeDocument definition) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("key", definition.getKey());
        view.put("label", definition.getLabel());
        view.put("eventName", definition.getEventName());
        view.put("aggregation", definition.getAggregation());
        view.put("property", definition.getProperty());
        view.put("lastComputedAt", definition.getLastComputedAt());
        return view;
    }

    private String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest(field + " is required");
        }
        return value.trim();
    }

    private String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
