package com.engage.segment.dto;

import jakarta.validation.constraints.NotBlank;

public record SegmentRuleRequest(
        @NotBlank String type,
        @NotBlank String field,
        @NotBlank String operator,
        String value,
        Integer withinDays,
        Integer minCount
) {
}
