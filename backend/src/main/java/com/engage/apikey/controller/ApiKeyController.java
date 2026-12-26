package com.engage.apikey.controller;

import com.engage.apikey.dto.ApiKeyResponse;
import com.engage.apikey.dto.CreateApiKeyRequest;
import com.engage.apikey.service.ApiKeyService;
import com.engage.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/api-keys")
@Tag(name = "API keys")
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    public ApiKeyController(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('apikeys:manage')")
    public ApiResponse<List<ApiKeyResponse>> list() {
        return ApiResponse.ok("API keys loaded", apiKeyService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('apikeys:manage')")
    public ApiResponse<ApiKeyResponse> create(@Valid @RequestBody CreateApiKeyRequest request) {
        return ApiResponse.ok("API key created. Copy the secret now; it is not stored in retrievable form.", apiKeyService.create(request));
    }

    @PostMapping("/{keyId}/revoke")
    @PreAuthorize("hasAuthority('apikeys:manage')")
    public ApiResponse<ApiKeyResponse> revoke(@PathVariable String keyId) {
        return ApiResponse.ok("API key revoked", apiKeyService.revoke(keyId));
    }
}
