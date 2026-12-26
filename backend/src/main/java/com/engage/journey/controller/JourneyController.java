package com.engage.journey.controller;

import com.engage.common.api.ApiResponse;
import com.engage.journey.dto.CreateJourneyRequest;
import com.engage.journey.dto.JourneyEnrollmentResponse;
import com.engage.journey.dto.JourneyOverviewResponse;
import com.engage.journey.dto.JourneyResponse;
import com.engage.journey.service.JourneyExecutionService;
import com.engage.journey.service.JourneyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/journeys")
@Tag(name = "Journeys")
public class JourneyController {

    private final JourneyService journeyService;
    private final JourneyExecutionService journeyExecutionService;

    public JourneyController(JourneyService journeyService, JourneyExecutionService journeyExecutionService) {
        this.journeyService = journeyService;
        this.journeyExecutionService = journeyExecutionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('journeys:read')")
    @Operation(summary = "List journeys for the current organization")
    public ApiResponse<List<JourneyResponse>> list() {
        return ApiResponse.ok("Journeys loaded", journeyService.list());
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('journeys:read')")
    @Operation(summary = "Count stored journeys")
    public ApiResponse<JourneyOverviewResponse> overview() {
        return ApiResponse.ok("Journey overview loaded", journeyService.overview());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('journeys:write')")
    @Operation(summary = "Create a draft journey from a stored segment and steps")
    public ApiResponse<JourneyResponse> create(@Valid @RequestBody CreateJourneyRequest request) {
        return ApiResponse.ok("Journey created", journeyService.create(request));
    }

    @GetMapping("/{journeyId}")
    @PreAuthorize("hasAuthority('journeys:read')")
    @Operation(summary = "Load one journey")
    public ApiResponse<JourneyResponse> get(@PathVariable String journeyId) {
        return ApiResponse.ok("Journey loaded", journeyService.get(journeyId));
    }

    @PatchMapping("/{journeyId}")
    @PreAuthorize("hasAuthority('journeys:write')")
    @Operation(summary = "Update a draft journey from the visual editor")
    public ApiResponse<JourneyResponse> update(@PathVariable String journeyId, @Valid @RequestBody CreateJourneyRequest request) {
        return ApiResponse.ok("Journey draft saved", journeyService.update(journeyId, request));
    }

    @PostMapping("/{journeyId}/publish")
    @PreAuthorize("hasAuthority('journeys:publish')")
    @Operation(summary = "Publish a journey definition without enrolling customers")
    public ApiResponse<JourneyResponse> publish(@PathVariable String journeyId) {
        return ApiResponse.ok(
                "Journey published. Execute the journey to enroll customers currently in the entry segment.",
                journeyService.publish(journeyId)
        );
    }

    @PostMapping("/{journeyId}/execute")
    @PreAuthorize("hasAuthority('journeys:publish')")
    @Operation(summary = "Enroll current entry-segment members and advance steps from stored time and events")
    public ApiResponse<List<JourneyEnrollmentResponse>> execute(@PathVariable String journeyId) {
        return ApiResponse.ok(
                "Journey executed from stored segment membership, wait times, and events. Campaign steps send only when the channel is ready.",
                journeyExecutionService.execute(journeyId)
        );
    }

    @GetMapping("/{journeyId}/enrollments")
    @PreAuthorize("hasAuthority('journeys:read')")
    @Operation(summary = "List stored journey enrollments")
    public ApiResponse<List<JourneyEnrollmentResponse>> enrollments(@PathVariable String journeyId) {
        return ApiResponse.ok("Journey enrollments loaded", journeyExecutionService.list(journeyId));
    }
}
