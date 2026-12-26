package com.engage.personalization.controller;

import com.engage.common.api.ApiResponse;
import com.engage.personalization.dto.PersonalizationPreviewResponse;
import com.engage.personalization.dto.PreviewPersonalizationRequest;
import com.engage.personalization.service.PersonalizationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/personalization")
@Tag(name = "Personalization")
public class PersonalizationController {

    private final PersonalizationService personalizationService;

    public PersonalizationController(PersonalizationService personalizationService) {
        this.personalizationService = personalizationService;
    }

    @PostMapping("/preview")
    @PreAuthorize("hasAuthority('personalization:read')")
    public ApiResponse<PersonalizationPreviewResponse> preview(@Valid @RequestBody PreviewPersonalizationRequest request) {
        return ApiResponse.ok("Personalization preview rendered from the stored profile", personalizationService.preview(request));
    }
}
