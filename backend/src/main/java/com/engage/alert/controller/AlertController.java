package com.engage.alert.controller;

import com.engage.alert.document.AlertRuleDocument;
import com.engage.alert.repository.AlertRuleRepository;
import com.engage.analytics.dto.CampaignAnalyticsResponse;
import com.engage.analytics.service.AnalyticsService;
import com.engage.common.api.ApiResponse;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertRuleRepository alertRuleRepository;
    private final AnalyticsService analyticsService;

    public AlertController(AlertRuleRepository alertRuleRepository, AnalyticsService analyticsService) {
        this.alertRuleRepository = alertRuleRepository;
        this.analyticsService = analyticsService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<List<Map<String, Object>>> list() {
        CampaignAnalyticsResponse analytics = analyticsService.campaigns();
        List<Map<String, Object>> items = new ArrayList<>();
        for (AlertRuleDocument rule : alertRuleRepository.findByTenantIdOrderByCreatedAtDesc(TenantContext.requireTenantId())) {
            long value = metricValue(analytics, rule.getMetric());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("alertId", rule.getAlertId());
            item.put("name", rule.getName());
            item.put("metric", rule.getMetric());
            item.put("threshold", rule.getThreshold());
            item.put("value", value);
            item.put("firing", rule.isEnabled() && value < rule.getThreshold());
            items.add(item);
        }
        return ApiResponse.ok("Alerts evaluated from stored campaign analytics", items);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> request) {
        String name = String.valueOf(request.getOrDefault("name", "")).trim();
        String metric = String.valueOf(request.getOrDefault("metric", "sent")).trim();
        if (name.isBlank()) {
            throw ApiException.badRequest("Alert name is required");
        }
        long threshold = request.get("threshold") instanceof Number number ? number.longValue() : 0;
        AlertRuleDocument rule = new AlertRuleDocument();
        rule.setTenantId(TenantContext.requireTenantId());
        rule.setAlertId("alt_" + UUID.randomUUID().toString().replace("-", ""));
        rule.setName(name);
        rule.setMetric(metric);
        rule.setThreshold(threshold);
        rule.setEnabled(true);
        alertRuleRepository.save(rule);
        return ApiResponse.ok("Alert rule stored", Map.of("alertId", rule.getAlertId(), "name", rule.getName()));
    }

    private long metricValue(CampaignAnalyticsResponse analytics, String metric) {
        return switch (metric) {
            case "opens" -> analytics.opens();
            case "clicks" -> analytics.clicks();
            case "conversions" -> analytics.conversions();
            default -> analytics.sent();
        };
    }
}
