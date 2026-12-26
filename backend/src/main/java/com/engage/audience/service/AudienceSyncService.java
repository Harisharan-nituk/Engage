package com.engage.audience.service;

import com.engage.audience.document.AudienceDestinationDocument;
import com.engage.audience.repository.AudienceDestinationRepository;
import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.common.util.Hashing;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.segment.repository.SegmentMembershipRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AudienceSyncService {

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private final AudienceDestinationRepository destinationRepository;
    private final SegmentMembershipRepository membershipRepository;
    private final CustomerProfileRepository profileRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public AudienceSyncService(
            AudienceDestinationRepository destinationRepository,
            SegmentMembershipRepository membershipRepository,
            CustomerProfileRepository profileRepository,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.destinationRepository = destinationRepository;
        this.membershipRepository = membershipRepository;
        this.profileRepository = profileRepository;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> list() {
        return destinationRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::toView)
                .toList();
    }

    public Map<String, Object> save(Map<String, String> request) {
        String name = required(request.get("name"), "name");
        AudienceDestinationDocument destination = new AudienceDestinationDocument();
        destination.setTenantId(TenantContext.requireTenantId());
        destination.setDestinationId("aud_" + UUID.randomUUID().toString().replace("-", ""));
        destination.setName(name);
        destination.setProvider(blankTo(request.get("provider"), "CUSTOM").toUpperCase(Locale.ROOT));
        destination.setEndpoint(blankToNull(request.get("endpoint")));
        destination.setLastStatus("NEVER_SYNCED");
        destination = destinationRepository.save(destination);
        auditService.recordCurrent("AUDIENCE_DESTINATION_SAVED", "audience_destination", destination.getDestinationId(), Map.of("name", destination.getName()));
        return toView(destination);
    }

    public Map<String, Object> sync(String destinationId, String segmentId) {
        String tenantId = TenantContext.requireTenantId();
        AudienceDestinationDocument destination = destinationRepository.findByTenantIdAndDestinationId(tenantId, destinationId)
                .orElseThrow(() -> ApiException.notFound("Audience destination not found"));
        List<String> hashedEmails = new ArrayList<>();
        membershipRepository.findByTenantIdAndSegmentId(tenantId, segmentId).forEach(member -> {
            CustomerProfileDocument profile = profileRepository.findByTenantIdAndCustomerId(tenantId, member.getCustomerId()).orElse(null);
            if (profile != null && profile.getStatus() == ProfileStatus.ACTIVE && profile.getEmail() != null && !profile.getEmail().isBlank()) {
                hashedEmails.add(Hashing.sha256(profile.getEmail().trim().toLowerCase(Locale.ROOT)));
            }
        });
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("segmentId", segmentId);
        payload.put("hashedEmails", hashedEmails);
        payload.put("recordCount", hashedEmails.size());
        if (destination.getEndpoint() == null || destination.getEndpoint().isBlank()) {
            destination.setLastStatus("EXPORTED_LOCALLY");
            destination.setLastSyncedAt(Instant.now());
            destinationRepository.save(destination);
            Map<String, Object> result = toView(destination);
            result.putAll(payload);
            result.put("acceptedByProvider", false);
            return result;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(destination.getEndpoint()))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            boolean accepted = response.statusCode() >= 200 && response.statusCode() < 300;
            destination.setLastStatus(accepted ? "SYNCED" : "FAILED");
            destination.setLastSyncedAt(Instant.now());
            destinationRepository.save(destination);
            Map<String, Object> result = toView(destination);
            result.put("recordCount", hashedEmails.size());
            result.put("httpStatus", response.statusCode());
            result.put("acceptedByProvider", accepted);
            return result;
        } catch (Exception ex) {
            destination.setLastStatus("FAILED");
            destination.setLastSyncedAt(Instant.now());
            destinationRepository.save(destination);
            Map<String, Object> result = toView(destination);
            result.put("recordCount", hashedEmails.size());
            result.put("acceptedByProvider", false);
            result.put("error", ex.getMessage());
            return result;
        }
    }

    private Map<String, Object> toView(AudienceDestinationDocument destination) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("destinationId", destination.getDestinationId());
        view.put("name", destination.getName());
        view.put("provider", destination.getProvider());
        view.put("endpoint", destination.getEndpoint());
        view.put("lastStatus", destination.getLastStatus());
        view.put("lastSyncedAt", destination.getLastSyncedAt());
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
