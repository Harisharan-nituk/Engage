package com.engage.customer.controller;

import com.engage.common.api.ApiResponse;
import com.engage.common.api.PageResponse;
import com.engage.customer.dto.Customer360Response;
import com.engage.customer.dto.CustomerOverviewResponse;
import com.engage.customer.dto.CustomerSummaryResponse;
import com.engage.customer.dto.ImportCustomersRequest;
import com.engage.customer.dto.ImportCustomersResponse;
import com.engage.customer.dto.MergeCustomerRequest;
import com.engage.customer.dto.SaveDeviceRequest;
import com.engage.customer.dto.UpsertCustomerRequest;
import com.engage.customer.dto.UpsertCustomerResponse;
import com.engage.customer.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
@Tag(name = "Customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('customers:read')")
    @Operation(summary = "List customer profiles for the current organization")
    public ApiResponse<PageResponse<CustomerSummaryResponse>> list(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.ok("Customers loaded", customerService.list(q, page, size));
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('customers:read')")
    @Operation(summary = "Count active profiles and open identity conflicts")
    public ApiResponse<CustomerOverviewResponse> overview() {
        return ApiResponse.ok("Customer overview loaded", customerService.overview());
    }

    @PostMapping("/import")
    @PreAuthorize("hasAuthority('customers:write')")
    @Operation(summary = "Import customer profiles using the same identity resolution as a single upsert")
    public ApiResponse<ImportCustomersResponse> importCustomers(@Valid @RequestBody ImportCustomersRequest request) {
        int created = 0;
        int updated = 0;
        int conflicts = 0;
        for (UpsertCustomerRequest customer : request.customers()) {
            UpsertCustomerResponse response = customerService.upsert(customer);
            if (response.conflict()) {
                conflicts++;
            } else if (response.created()) {
                created++;
            } else {
                updated++;
            }
        }
        return ApiResponse.ok("Customer import finished", new ImportCustomersResponse(request.customers().size(), created, updated, conflicts));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('customers:write')")
    @Operation(summary = "Create or update a customer using deterministic identity resolution")
    public ApiResponse<UpsertCustomerResponse> upsert(@Valid @RequestBody UpsertCustomerRequest request) {
        UpsertCustomerResponse response = customerService.upsert(request);
        if (response.conflict()) {
            return ApiResponse.ok("Identity conflict recorded. Profiles were not merged automatically.", response);
        }
        return ApiResponse.ok(response.created() ? "Customer created" : "Customer updated", response);
    }

    @GetMapping("/{customerId}")
    @PreAuthorize("hasAuthority('customers:read')")
    @Operation(summary = "Load Customer 360 for one profile")
    public ApiResponse<Customer360Response> get(@PathVariable String customerId) {
        return ApiResponse.ok("Customer loaded", customerService.get(customerId));
    }

    @PatchMapping("/{customerId}")
    @PreAuthorize("hasAuthority('customers:write')")
    @Operation(summary = "Update a customer profile")
    public ApiResponse<CustomerSummaryResponse> update(
            @PathVariable String customerId,
            @Valid @RequestBody UpsertCustomerRequest request
    ) {
        return ApiResponse.ok("Customer updated", customerService.update(customerId, request));
    }

    @PutMapping("/{customerId}/devices")
    @PreAuthorize("hasAuthority('customers:write')")
    @Operation(summary = "Store push and web push destinations for a customer")
    public ApiResponse<CustomerSummaryResponse> saveDevices(
            @PathVariable String customerId,
            @Valid @RequestBody SaveDeviceRequest request
    ) {
        return ApiResponse.ok("Customer devices saved", customerService.saveDevices(customerId, request));
    }

    @PostMapping("/{customerId}/merge")
    @PreAuthorize("hasAuthority('customers:write')")
    @Operation(summary = "Merge another profile into this customer")
    public ApiResponse<CustomerSummaryResponse> merge(
            @PathVariable String customerId,
            @Valid @RequestBody MergeCustomerRequest request
    ) {
        return ApiResponse.ok("Profiles merged", customerService.merge(customerId, request));
    }
}
