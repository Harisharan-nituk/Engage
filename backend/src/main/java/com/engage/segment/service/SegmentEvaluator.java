package com.engage.segment.service;

import com.engage.customer.document.CustomerProfileDocument;
import com.engage.event.document.CustomerEventDocument;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.segment.document.SegmentDocument;
import com.engage.segment.document.SegmentRule;
import com.engage.segment.enums.SegmentMatch;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Component
public class SegmentEvaluator {

    private final CustomerEventRepository eventRepository;

    public SegmentEvaluator(CustomerEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public boolean matches(SegmentDocument segment, CustomerProfileDocument profile) {
        List<SegmentRule> rules = segment.getRules();
        if (rules == null || rules.isEmpty()) {
            return false;
        }
        if (segment.getMatch() == SegmentMatch.ANY) {
            return rules.stream().anyMatch(rule -> matchesRule(rule, profile));
        }
        return rules.stream().allMatch(rule -> matchesRule(rule, profile));
    }

    private boolean matchesRule(SegmentRule rule, CustomerProfileDocument profile) {
        String type = rule.getType() == null ? "" : rule.getType().trim().toUpperCase(Locale.ROOT);
        if ("PROFILE".equals(type)) {
            return matchesProfile(rule, profile);
        }
        if ("EVENT".equals(type)) {
            return matchesEvent(rule, profile);
        }
        return false;
    }

    private boolean matchesProfile(SegmentRule rule, CustomerProfileDocument profile) {
        String actual = profileValue(profile, rule.getField());
        String operator = rule.getOperator().trim().toUpperCase(Locale.ROOT);
        return switch (operator) {
            case "EXISTS" -> actual != null && !actual.isBlank();
            case "NOT_EXISTS" -> actual == null || actual.isBlank();
            case "EQUALS" -> actual != null && rule.getValue() != null && actual.equalsIgnoreCase(rule.getValue().trim());
            case "CONTAINS" -> actual != null && rule.getValue() != null
                    && actual.toLowerCase(Locale.ROOT).contains(rule.getValue().trim().toLowerCase(Locale.ROOT));
            default -> false;
        };
    }

    private boolean matchesEvent(SegmentRule rule, CustomerProfileDocument profile) {
        List<CustomerEventDocument> events = eventRepository.findByTenantIdAndCustomerIdAndEventName(
                profile.getTenantId(),
                profile.getCustomerId(),
                rule.getField().trim()
        );
        Instant cutoff = rule.getWithinDays() == null || rule.getWithinDays() <= 0
                ? null
                : Instant.now().minus(rule.getWithinDays(), ChronoUnit.DAYS);
        long count = events.stream()
                .filter(event -> cutoff == null || (event.getOccurredAt() != null && !event.getOccurredAt().isBefore(cutoff)))
                .count();
        String operator = rule.getOperator().trim().toUpperCase(Locale.ROOT);
        int minCount = rule.getMinCount() == null || rule.getMinCount() < 1 ? 1 : rule.getMinCount();
        return switch (operator) {
            case "PERFORMED" -> count >= minCount;
            case "NOT_PERFORMED" -> count == 0;
            default -> false;
        };
    }

    private String profileValue(CustomerProfileDocument profile, String field) {
        if (field == null) {
            return null;
        }
        return switch (field.trim()) {
            case "email" -> profile.getEmail();
            case "phone" -> profile.getPhone();
            case "externalId" -> profile.getExternalId();
            case "firstName" -> profile.getFirstName();
            case "lastName" -> profile.getLastName();
            case "city" -> profile.getCity();
            case "country" -> profile.getCountry();
            case "language" -> profile.getLanguage();
            case "gender" -> profile.getGender();
            default -> {
                if (field.startsWith("custom.") && profile.getCustomAttributes() != null) {
                    Object value = profile.getCustomAttributes().get(field.substring("custom.".length()));
                    yield value == null ? null : String.valueOf(value);
                }
                yield null;
            }
        };
    }
}
