package com.engage.survey.dto;

import java.time.Instant;

public record SurveyViewResponse(
        String surveyId,
        String name,
        String question,
        String status,
        long responses,
        Double averageScore,
        Integer nps,
        Instant createdAt
) {
}
