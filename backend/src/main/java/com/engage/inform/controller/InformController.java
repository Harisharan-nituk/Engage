package com.engage.inform.controller;

import com.engage.common.api.ApiResponse;
import com.engage.common.tenant.TenantContext;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.enums.DeliverySourceType;
import com.engage.delivery.service.DeliveryService;
import com.engage.inform.dto.InformSendRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/inform")
public class InformController {

    private final DeliveryService deliveryService;

    public InformController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping("/send")
    @PreAuthorize("hasAuthority('transactional:write')")
    public ApiResponse<DeliveryResult> send(@Valid @RequestBody InformSendRequest request) {
        DeliveryResult result = deliveryService.deliverToCustomer(
                TenantContext.requireTenantId(),
                request.customerId(),
                request.channel(),
                request.subject(),
                request.body(),
                DeliverySourceType.INFORM,
                "inform"
        );
        String message = result.status().name().equals("SENT")
                ? "Inform message accepted by the provider or inbox"
                : "Inform message was not marked sent";
        return ApiResponse.ok(message, result);
    }
}
