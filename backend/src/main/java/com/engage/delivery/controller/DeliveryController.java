package com.engage.delivery.controller;

import com.engage.common.api.ApiResponse;
import com.engage.delivery.dto.DeliveryLogResponse;
import com.engage.delivery.dto.InAppMessageResponse;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.service.DeliveryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Delivery")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping("/deliveries")
    @PreAuthorize("hasAuthority('campaigns:read') or hasAuthority('transactional:read')")
    public ApiResponse<List<DeliveryLogResponse>> deliveries(
            @RequestParam(required = false) DeliverySourceType sourceType,
            @RequestParam(required = false) String sourceId,
            @RequestParam(required = false) String customerId
    ) {
        return ApiResponse.ok("Delivery logs loaded", deliveryService.list(sourceType, sourceId, customerId));
    }

    @GetMapping("/inbox")
    @PreAuthorize("hasAuthority('campaigns:read') or hasAuthority('customers:read')")
    public ApiResponse<List<InAppMessageResponse>> inbox(@RequestParam(required = false) String customerId) {
        return ApiResponse.ok("In-app inbox loaded", deliveryService.inbox(customerId));
    }

    @PostMapping("/inbox/{messageId}/read")
    @PreAuthorize("hasAuthority('campaigns:read') or hasAuthority('customers:read')")
    public ApiResponse<InAppMessageResponse> markRead(@PathVariable String messageId) {
        return ApiResponse.ok("Inbox message marked read", deliveryService.markInboxRead(messageId));
    }

    @GetMapping("/cards")
    @PreAuthorize("hasAuthority('campaigns:read') or hasAuthority('customers:read')")
    public ApiResponse<List<InAppMessageResponse>> cards(@RequestParam(required = false) String customerId) {
        return ApiResponse.ok("Content cards loaded", deliveryService.cards(customerId));
    }

    @GetMapping("/onsite")
    @PreAuthorize("hasAuthority('campaigns:read') or hasAuthority('customers:read')")
    public ApiResponse<List<InAppMessageResponse>> onsite(@RequestParam(required = false) String customerId) {
        return ApiResponse.ok("On-site messages loaded", deliveryService.onsite(customerId));
    }
}
