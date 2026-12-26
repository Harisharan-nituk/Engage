package com.engage.export.controller;

import com.engage.common.api.ApiResponse;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.event.repository.CustomerEventRepository;
import com.engage.export.document.DataExportDocument;
import com.engage.export.repository.DataExportRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/exports")
public class DataExportController {

    private final DataExportRepository exportRepository;
    private final CustomerProfileRepository profileRepository;
    private final CustomerEventRepository eventRepository;

    public DataExportController(
            DataExportRepository exportRepository,
            CustomerProfileRepository profileRepository,
            CustomerEventRepository eventRepository
    ) {
        this.exportRepository = exportRepository;
        this.profileRepository = profileRepository;
        this.eventRepository = eventRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('customers:read') or hasAuthority('events:read')")
    public ApiResponse<List<Map<String, Object>>> list() {
        List<Map<String, Object>> items = exportRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId()).stream()
                .map(this::summary)
                .toList();
        return ApiResponse.ok("Exports loaded from stored records", items);
    }

    @GetMapping("/{exportId}")
    @PreAuthorize("hasAuthority('customers:read') or hasAuthority('events:read')")
    public ApiResponse<DataExportDocument> get(@PathVariable String exportId) {
        return ApiResponse.ok("Export loaded", exportRepository.findByTenantIdAndExportId(TenantContext.requireTenantId(), exportId)
                .orElseThrow(() -> ApiException.notFound("Export not found")));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('customers:write') or hasAuthority('events:read')")
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, String> request) {
        String type = request.getOrDefault("type", "CUSTOMERS").toUpperCase();
        String tenantId = TenantContext.requireTenantId();
        List<Map<String, Object>> records = new ArrayList<>();
        if ("EVENTS".equals(type)) {
            eventRepository.findByTenantId(tenantId).forEach(event -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("eventId", event.getEventId());
                row.put("customerId", event.getCustomerId());
                row.put("eventName", event.getEventName());
                row.put("occurredAt", event.getOccurredAt() == null ? null : event.getOccurredAt().toString());
                records.add(row);
            });
        } else {
            profileRepository.findByTenantIdAndStatus(tenantId, ProfileStatus.ACTIVE).forEach(profile -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("customerId", profile.getCustomerId());
                row.put("email", profile.getEmail());
                row.put("phone", profile.getPhone());
                row.put("city", profile.getCity());
                records.add(row);
            });
            type = "CUSTOMERS";
        }
        DataExportDocument document = new DataExportDocument();
        document.setTenantId(tenantId);
        document.setExportId("exp_" + UUID.randomUUID().toString().replace("-", ""));
        document.setType(type);
        document.setRecordCount(records.size());
        document.setRecords(records);
        exportRepository.save(document);
        return ApiResponse.ok("Export stored from current records", summary(document));
    }

    private Map<String, Object> summary(DataExportDocument document) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("exportId", document.getExportId());
        item.put("type", document.getType());
        item.put("recordCount", document.getRecordCount());
        item.put("createdAt", document.getCreatedAt());
        return item;
    }
}
