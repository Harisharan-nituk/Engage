package com.engage.inbound.controller;

import com.engage.common.api.ApiResponse;
import com.engage.common.exception.ApiException;
import com.engage.event.dto.IngestEventRequest;
import com.engage.event.dto.IngestEventResponse;
import com.engage.event.service.EventService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/inbound")
public class InboundController {

    private final EventService eventService;

    public InboundController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('events:write','customers:write')")
    public ApiResponse<IngestEventResponse> ingest(@RequestBody Map<String, String> request) {
        String customerId = request.get("customerId");
        String body = request.get("body");
        if (customerId == null || customerId.isBlank() || body == null || body.isBlank()) {
            throw ApiException.badRequest("customerId and body are required");
        }
        IngestEventResponse response = eventService.ingest(new IngestEventRequest(
                null,
                "Inbound Message",
                Instant.now(),
                customerId,
                null,
                null,
                null,
                null,
                Map.of(
                        "channel", request.getOrDefault("channel", "SMS"),
                        "body", body
                ),
                "inbound",
                request.get("channel"),
                null
        ));
        return ApiResponse.ok("Inbound message stored as an event", response);
    }
}
