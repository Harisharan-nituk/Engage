package com.engage.event.controller;

import com.engage.common.api.ApiResponse;
import com.engage.common.api.PageResponse;
import com.engage.event.dto.BatchIngestRequest;
import com.engage.event.dto.EventOverviewResponse;
import com.engage.event.dto.EventResponse;
import com.engage.event.dto.IngestEventRequest;
import com.engage.event.dto.IngestEventResponse;
import com.engage.event.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/events")
@Tag(name = "Events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('events:write','customers:write')")
    @Operation(summary = "Ingest one customer event")
    public ApiResponse<IngestEventResponse> ingest(@Valid @RequestBody IngestEventRequest request) {
        IngestEventResponse response = eventService.ingest(request);
        if (response.duplicate()) {
            return ApiResponse.ok("Duplicate event ignored", response);
        }
        if (response.conflict()) {
            return ApiResponse.ok("Event stored without a profile because identity conflict must be resolved first", response);
        }
        return ApiResponse.ok("Event ingested", response);
    }

    @PostMapping("/batch")
    @PreAuthorize("hasAnyAuthority('events:write','customers:write')")
    @Operation(summary = "Ingest up to 100 customer events")
    public ApiResponse<List<IngestEventResponse>> ingestBatch(@Valid @RequestBody BatchIngestRequest request) {
        return ApiResponse.ok("Batch ingested", eventService.ingestBatch(request));
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyAuthority('events:write','customers:write')")
    @Operation(summary = "Import stored warehouse or file events using the same identity resolution as ingest")
    public ApiResponse<List<IngestEventResponse>> importEvents(@Valid @RequestBody BatchIngestRequest request) {
        return ApiResponse.ok("Event import finished from the submitted records", eventService.ingestBatch(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('events:read')")
    @Operation(summary = "List stored events for the current organization")
    public ApiResponse<PageResponse<EventResponse>> list(
            @RequestParam(required = false) String customerId,
            @RequestParam(required = false) String eventName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok("Events loaded", eventService.list(customerId, eventName, page, size));
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('events:read')")
    @Operation(summary = "Count stored events for the current organization")
    public ApiResponse<EventOverviewResponse> overview() {
        return ApiResponse.ok("Event overview loaded", eventService.overview());
    }

    @GetMapping("/{eventId}")
    @PreAuthorize("hasAuthority('events:read')")
    @Operation(summary = "Load one stored event")
    public ApiResponse<EventResponse> get(@PathVariable String eventId) {
        return ApiResponse.ok("Event loaded", eventService.get(eventId));
    }
}
