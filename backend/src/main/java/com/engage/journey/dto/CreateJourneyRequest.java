package com.engage.journey.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateJourneyRequest(
        @NotBlank @Size(max = 80) String name,
        @NotBlank String segmentId,
        @NotEmpty List<@Valid JourneyStepRequest> steps
) {
}
