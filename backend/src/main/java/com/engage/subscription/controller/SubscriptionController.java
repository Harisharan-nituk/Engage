package com.engage.subscription.controller;

import com.engage.common.api.ApiResponse;
import com.engage.subscription.service.SubscriptionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/subscription-groups")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('consent:read') or hasAuthority('campaigns:read')")
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok("Subscription groups loaded", subscriptionService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('consent:manage') or hasAuthority('campaigns:write')")
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, String> request) {
        return ApiResponse.ok("Subscription group created", subscriptionService.create(request.get("name"), request.get("channel")));
    }

    @PutMapping("/{groupId}/customers/{customerId}")
    @PreAuthorize("hasAuthority('consent:manage') or hasAuthority('customers:write')")
    public ApiResponse<Map<String, Object>> membership(
            @PathVariable String groupId,
            @PathVariable String customerId,
            @RequestBody Map<String, Boolean> request
    ) {
        boolean subscribed = Boolean.TRUE.equals(request.get("subscribed"));
        return ApiResponse.ok("Subscription membership saved", subscriptionService.setMembership(groupId, customerId, subscribed));
    }
}
