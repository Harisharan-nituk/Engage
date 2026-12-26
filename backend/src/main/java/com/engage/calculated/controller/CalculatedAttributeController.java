package com.engage.calculated.controller;

import com.engage.calculated.service.CalculatedAttributeService;
import com.engage.common.api.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/calculated-attributes")
public class CalculatedAttributeController {

    private final CalculatedAttributeService calculatedAttributeService;

    public CalculatedAttributeController(CalculatedAttributeService calculatedAttributeService) {
        this.calculatedAttributeService = calculatedAttributeService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('customers:read')")
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok("Calculated attributes loaded", calculatedAttributeService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('customers:write')")
    public ApiResponse<Map<String, Object>> save(@RequestBody Map<String, String> request) {
        return ApiResponse.ok("Calculated attribute stored", calculatedAttributeService.save(request));
    }

    @PostMapping("/{key}/recompute")
    @PreAuthorize("hasAuthority('customers:write')")
    public ApiResponse<Map<String, Object>> recompute(@PathVariable String key) {
        return ApiResponse.ok("Calculated attribute recomputed from stored events", calculatedAttributeService.recompute(key));
    }
}
