package com.engage.sdk.controller;

import com.engage.common.api.ApiResponse;
import com.engage.customer.dto.CustomerSummaryResponse;
import com.engage.customer.dto.SaveDeviceRequest;
import com.engage.customer.dto.UpsertCustomerRequest;
import com.engage.customer.dto.UpsertCustomerResponse;
import com.engage.customer.service.CustomerService;
import com.engage.sdk.dto.SdkPushRegisterRequest;
import com.engage.delivery.dto.InAppMessageResponse;
import com.engage.delivery.service.DeliveryService;
import com.engage.event.dto.IngestEventRequest;
import com.engage.event.dto.IngestEventResponse;
import com.engage.event.service.EventService;
import com.engage.personalization.dto.PlacementResponse;
import com.engage.personalization.service.PlacementService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sdk")
public class SdkController {

    private final EventService eventService;
    private final CustomerService customerService;
    private final DeliveryService deliveryService;
    private final PlacementService placementService;

    public SdkController(
            EventService eventService,
            CustomerService customerService,
            DeliveryService deliveryService,
            PlacementService placementService
    ) {
        this.eventService = eventService;
        this.customerService = customerService;
        this.deliveryService = deliveryService;
        this.placementService = placementService;
    }

    @PostMapping("/identify")
    @PreAuthorize("hasAuthority('customers:write')")
    public ApiResponse<UpsertCustomerResponse> identify(@Valid @RequestBody UpsertCustomerRequest request) {
        UpsertCustomerResponse response = customerService.upsert(request);
        if (response.conflict()) {
            return ApiResponse.ok("Identity conflict recorded. Profiles were not merged automatically.", response);
        }
        return ApiResponse.ok(response.created() ? "Customer identified" : "Customer updated", response);
    }

    @PostMapping("/events")
    @PreAuthorize("hasAuthority('events:write')")
    public ApiResponse<IngestEventResponse> ingest(@Valid @RequestBody IngestEventRequest request) {
        return ApiResponse.ok("SDK event ingested", eventService.ingest(request));
    }

    @PutMapping("/push")
    @PreAuthorize("hasAuthority('customers:write')")
    public ApiResponse<CustomerSummaryResponse> registerPush(@Valid @RequestBody SdkPushRegisterRequest request) {
        return ApiResponse.ok(
                "SDK push token saved",
                customerService.saveDevices(request.customerId(), new SaveDeviceRequest(request.pushToken(), null, null, null))
        );
    }

    @PutMapping("/customers/{customerId}/devices")
    @PreAuthorize("hasAuthority('customers:write')")
    public ApiResponse<CustomerSummaryResponse> devices(
            @PathVariable String customerId,
            @Valid @RequestBody SaveDeviceRequest request
    ) {
        return ApiResponse.ok("SDK devices saved", customerService.saveDevices(customerId, request));
    }

    @GetMapping("/inbox")
    @PreAuthorize("hasAuthority('customers:read')")
    public ApiResponse<List<InAppMessageResponse>> inbox(@RequestParam String customerId) {
        return ApiResponse.ok("SDK inbox loaded", deliveryService.inbox(customerId));
    }

    @GetMapping("/cards")
    @PreAuthorize("hasAuthority('customers:read')")
    public ApiResponse<List<InAppMessageResponse>> cards(@RequestParam String customerId) {
        return ApiResponse.ok("SDK cards loaded", deliveryService.cards(customerId));
    }

    @GetMapping("/onsite")
    @PreAuthorize("hasAuthority('customers:read')")
    public ApiResponse<List<InAppMessageResponse>> onsite(@RequestParam String customerId) {
        return ApiResponse.ok("SDK on-site messages loaded", deliveryService.onsite(customerId));
    }

    @GetMapping("/personalization")
    @PreAuthorize("hasAuthority('customers:read')")
    public ApiResponse<List<PlacementResponse>> personalization(
            @RequestParam String customerId,
            @RequestParam(required = false) String page
    ) {
        return ApiResponse.ok("Website personalization loaded from stored placements", placementService.forCustomer(customerId, page));
    }
}
