package com.engage.template.controller;

import com.engage.common.api.ApiResponse;
import com.engage.template.dto.CreateTemplateRequest;
import com.engage.template.dto.TemplateResponse;
import com.engage.template.service.TemplateService;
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
@RequestMapping("/api/v1/templates")
@Tag(name = "Templates")
public class TemplateController {

    private final TemplateService templateService;

    public TemplateController(TemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('templates:read')")
    public ApiResponse<List<TemplateResponse>> list() {
        return ApiResponse.ok("Templates loaded", templateService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('templates:write')")
    public ApiResponse<TemplateResponse> create(@Valid @RequestBody CreateTemplateRequest request) {
        return ApiResponse.ok("Template created", templateService.create(request));
    }

    @GetMapping("/{templateId}")
    @PreAuthorize("hasAuthority('templates:read')")
    public ApiResponse<TemplateResponse> get(@PathVariable String templateId) {
        return ApiResponse.ok("Template loaded", templateService.get(templateId));
    }
}
