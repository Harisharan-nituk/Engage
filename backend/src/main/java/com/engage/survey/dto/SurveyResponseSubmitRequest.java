package com.engage.survey.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SurveyResponseSubmitRequest(
        @NotBlank String customerId,
        @Min(0) @Max(10) int score,
        @Size(max = 500) String comment
) {
}
