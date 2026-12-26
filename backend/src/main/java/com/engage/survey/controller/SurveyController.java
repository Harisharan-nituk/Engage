package com.engage.survey.controller;

import com.engage.common.api.ApiResponse;
import com.engage.survey.dto.CreateSurveyRequest;
import com.engage.survey.dto.SurveyResponseSubmitRequest;
import com.engage.survey.dto.SurveyViewResponse;
import com.engage.survey.service.SurveyService;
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
@RequestMapping("/api/v1/surveys")
public class SurveyController {

    private final SurveyService surveyService;

    public SurveyController(SurveyService surveyService) {
        this.surveyService = surveyService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('surveys:read')")
    public ApiResponse<List<SurveyViewResponse>> list() {
        return ApiResponse.ok("Surveys loaded", surveyService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('surveys:write')")
    public ApiResponse<SurveyViewResponse> create(@Valid @RequestBody CreateSurveyRequest request) {
        return ApiResponse.ok("Survey created", surveyService.create(request));
    }

    @PostMapping("/{surveyId}/responses")
    @PreAuthorize("hasAuthority('surveys:write') or hasAuthority('customers:write')")
    public ApiResponse<SurveyViewResponse> submit(
            @PathVariable String surveyId,
            @Valid @RequestBody SurveyResponseSubmitRequest request
    ) {
        return ApiResponse.ok("Survey response stored", surveyService.submit(surveyId, request));
    }
}
