package com.engage.tracking.controller;

import com.engage.common.api.ApiResponse;
import com.engage.tracking.service.PreferenceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/preferences")
public class PreferenceController {

    private final PreferenceService preferenceService;

    public PreferenceController(PreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @GetMapping("/{token}")
    public ApiResponse<Map<String, Object>> load(@PathVariable String token) {
        return ApiResponse.ok("Preferences loaded", preferenceService.load(token));
    }

    @PutMapping("/{token}")
    public ApiResponse<Map<String, Object>> update(@PathVariable String token, @RequestBody Map<String, String> request) {
        return ApiResponse.ok("Preference saved", preferenceService.update(token, request.get("channel"), request.get("status")));
    }
}
