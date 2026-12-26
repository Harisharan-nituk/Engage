package com.engage.personalization.service;

import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.personalization.dto.PersonalizationPreviewResponse;
import com.engage.personalization.dto.PreviewPersonalizationRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PersonalizationService {

    private static final Pattern TOKEN = Pattern.compile("\\{\\{\\s*([A-Za-z][A-Za-z0-9_]*)\\s*}}");

    private final CustomerProfileRepository profileRepository;

    public PersonalizationService(CustomerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public PersonalizationPreviewResponse preview(PreviewPersonalizationRequest request) {
        CustomerProfileDocument profile = profileRepository
                .findByTenantIdAndCustomerId(TenantContext.requireTenantId(), request.customerId())
                .filter(item -> item.getStatus() == ProfileStatus.ACTIVE)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        Map<String, String> values = values(profile);
        List<String> missing = new ArrayList<>();
        String subject = render(request.subject(), values, missing);
        String body = render(request.body(), values, missing);
        return new PersonalizationPreviewResponse(profile.getCustomerId(), subject, body, missing.stream().distinct().toList());
    }

    public RenderedMessage renderForCustomer(String tenantId, String customerId, String subject, String body) {
        return renderForCustomer(tenantId, customerId, subject, body, Map.of());
    }

    public RenderedMessage renderForCustomer(String tenantId, String customerId, String subject, String body, Map<String, String> extra) {
        CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(tenantId, customerId).orElse(null);
        if (profile == null) {
            return new RenderedMessage(subject, body);
        }
        Map<String, String> values = values(profile);
        if (extra != null) {
            extra.forEach((key, value) -> put(values, key, value));
        }
        List<String> missing = new ArrayList<>();
        return new RenderedMessage(render(subject, values, missing), render(body, values, missing));
    }

    public record RenderedMessage(String subject, String body) {
    }

    private Map<String, String> values(CustomerProfileDocument profile) {
        Map<String, String> values = new LinkedHashMap<>();
        put(values, "customerId", profile.getCustomerId());
        put(values, "firstName", profile.getFirstName());
        put(values, "lastName", profile.getLastName());
        put(values, "email", profile.getEmail());
        put(values, "phone", profile.getPhone());
        put(values, "city", profile.getCity());
        put(values, "country", profile.getCountry());
        put(values, "language", profile.getLanguage());
        if (profile.getCustomAttributes() != null) {
            profile.getCustomAttributes().forEach((key, value) -> put(values, key, value == null ? null : String.valueOf(value)));
        }
        return values;
    }

    private String render(String template, Map<String, String> values, List<String> missing) {
        if (template == null) {
            return null;
        }
        Matcher matcher = TOKEN.matcher(template);
        StringBuilder rendered = new StringBuilder();
        while (matcher.find()) {
            String token = matcher.group(1);
            String value = values.get(token);
            if (value == null) {
                missing.add(token);
                matcher.appendReplacement(rendered, "");
            } else {
                matcher.appendReplacement(rendered, Matcher.quoteReplacement(value));
            }
        }
        matcher.appendTail(rendered);
        return rendered.toString();
    }

    private void put(Map<String, String> values, String key, String value) {
        if (value != null && !value.isBlank()) {
            values.put(key, value);
        }
    }
}
