package com.engage.analytics.controller;

import com.engage.analytics.dto.CampaignAnalyticsResponse;
import com.engage.analytics.dto.CohortAnalyticsResponse;
import com.engage.analytics.dto.CustomerAnalyticsResponse;
import com.engage.analytics.dto.DashboardResponse;
import com.engage.analytics.dto.FunnelAnalyticsResponse;
import com.engage.analytics.dto.PathAnalyticsResponse;
import com.engage.analytics.dto.PredictionResponse;
import com.engage.analytics.dto.ReachabilityResponse;
import com.engage.analytics.dto.RetentionAnalyticsResponse;
import com.engage.analytics.dto.RfmAnalyticsResponse;
import com.engage.analytics.dto.SaveDashboardRequest;
import com.engage.analytics.dto.SourceAnalyticsResponse;
import com.engage.analytics.service.AnalyticsService;
import com.engage.analytics.service.InsightsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.engage.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final InsightsService insightsService;

    public AnalyticsController(AnalyticsService analyticsService, InsightsService insightsService) {
        this.analyticsService = analyticsService;
        this.insightsService = insightsService;
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAuthority('analytics:read')")
    @Operation(summary = "Count stored profiles and events")
    public ApiResponse<CustomerAnalyticsResponse> customers() {
        return ApiResponse.ok("Customer analytics loaded", analyticsService.customers());
    }

    @GetMapping("/campaigns")
    @PreAuthorize("hasAuthority('analytics:read')")
    @Operation(summary = "Summarize stored campaigns without delivery metrics")
    public ApiResponse<CampaignAnalyticsResponse> campaigns() {
        return ApiResponse.ok("Campaign analytics loaded", analyticsService.campaigns());
    }

    @GetMapping("/funnels")
    @PreAuthorize("hasAuthority('analytics:read')")
    @Operation(summary = "Count customers who performed stored events in order")
    public ApiResponse<FunnelAnalyticsResponse> funnels(@RequestParam String steps) {
        List<String> eventNames = Arrays.asList(steps.split(","));
        return ApiResponse.ok("Funnel analytics loaded", analyticsService.funnel(eventNames));
    }

    @GetMapping("/cohorts")
    @PreAuthorize("hasAuthority('analytics:read')")
    @Operation(summary = "Group stored profiles by registration month")
    public ApiResponse<CohortAnalyticsResponse> cohorts() {
        return ApiResponse.ok("Cohort analytics loaded", analyticsService.cohorts());
    }

    @GetMapping("/retention")
    @PreAuthorize("hasAuthority('analytics:read')")
    @Operation(summary = "Count customers with a later stored event after the retention window")
    public ApiResponse<RetentionAnalyticsResponse> retention(@RequestParam(defaultValue = "7") int days) {
        return ApiResponse.ok("Retention analytics loaded", analyticsService.retention(days));
    }

    @GetMapping("/paths")
    @PreAuthorize("hasAuthority('analytics:read')")
    @Operation(summary = "Build forward or reverse user paths from stored events")
    public ApiResponse<PathAnalyticsResponse> paths(
            @RequestParam String event,
            @RequestParam(defaultValue = "FORWARD") String direction,
            @RequestParam(defaultValue = "5") int steps,
            @RequestParam(defaultValue = "168") int windowHours,
            @RequestParam(defaultValue = "true") boolean collapseRepeats,
            @RequestParam(required = false) String excludeEvents,
            @RequestParam(required = false) String segmentId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to
    ) {
        return ApiResponse.ok(
                "User path analysis loaded from stored events",
                analyticsService.paths(event, direction, steps, windowHours, collapseRepeats, excludeEvents, segmentId, from, to)
        );
    }

    @GetMapping("/rfm")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<RfmAnalyticsResponse> rfm(@RequestParam(required = false) String purchaseEvent) {
        return ApiResponse.ok("RFM analytics loaded from stored purchase events", insightsService.rfm(purchaseEvent));
    }

    @GetMapping("/predictions")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<List<PredictionResponse>> predictions() {
        return ApiResponse.ok("Predictions computed from stored events and engagement", insightsService.predictions());
    }

    @GetMapping("/predictions/{customerId}")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<PredictionResponse> prediction(@PathVariable String customerId) {
        return ApiResponse.ok("Customer prediction computed from stored records", insightsService.predictionFor(customerId));
    }

    @GetMapping("/reachability")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<ReachabilityResponse> reachability() {
        return ApiResponse.ok("Reachability loaded from stored profiles and consent", insightsService.reachability());
    }

    @GetMapping("/sources")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<SourceAnalyticsResponse> sources() {
        return ApiResponse.ok("Source analytics loaded from stored events", insightsService.sources());
    }

    @GetMapping("/dashboards")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<List<DashboardResponse>> dashboards() {
        return ApiResponse.ok("Dashboards loaded", insightsService.dashboards());
    }

    @PostMapping("/dashboards")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<DashboardResponse> saveDashboard(@Valid @RequestBody SaveDashboardRequest request) {
        return ApiResponse.ok("Dashboard saved", insightsService.saveDashboard(request));
    }

    @GetMapping("/dashboards/{dashboardId}")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<DashboardResponse> dashboard(@PathVariable String dashboardId) {
        return ApiResponse.ok("Dashboard loaded from stored records", insightsService.dashboard(dashboardId));
    }

    @GetMapping("/revenue")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<java.util.Map<String, Object>> revenue(@RequestParam(required = false) String purchaseEvent) {
        return ApiResponse.ok("Revenue loaded from stored purchase events", insightsService.revenue(purchaseEvent));
    }

    @GetMapping("/clicks")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<java.util.List<java.util.Map<String, Object>>> clicks() {
        return ApiResponse.ok("Click destinations loaded from stored click records", insightsService.clickMap());
    }

    @GetMapping("/journeys")
    @PreAuthorize("hasAuthority('analytics:read')")
    public ApiResponse<java.util.List<java.util.Map<String, Object>>> journeys() {
        return ApiResponse.ok("Journey analytics loaded from stored enrollments", insightsService.journeys());
    }
}
