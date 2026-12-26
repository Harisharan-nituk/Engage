package com.engage.segment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateSegmentRequest(
        @NotBlank @Size(max = 80) String name,
        @Size(max = 240) String description,
        @NotBlank String match,
        @NotEmpty @Size(max = 20) List<@Valid SegmentRuleRequest> rules
) {
}
