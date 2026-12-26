package com.engage.survey.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSurveyRequest(
        @NotBlank @Size(max = 80) String name,
        @NotBlank @Size(max = 240) String question
) {
}
