package com.engage.coupon.controller;

import com.engage.common.api.ApiResponse;
import com.engage.coupon.service.CouponService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/coupons")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('campaigns:read')")
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok("Coupon pools loaded", couponService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('campaigns:write')")
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<String> codes = request.get("codes") instanceof List<?> list
                ? list.stream().map(String::valueOf).toList()
                : List.of();
        return ApiResponse.ok("Coupon pool stored", couponService.create(String.valueOf(request.getOrDefault("name", "")), codes));
    }
}
