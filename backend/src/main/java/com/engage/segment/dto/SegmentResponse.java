package com.engage.segment.dto;

import com.engage.segment.document.SegmentRule;
import com.engage.segment.enums.SegmentMatch;
import com.engage.segment.enums.SegmentStatus;

import java.time.Instant;
import java.util.List;

public record SegmentResponse(
        String segmentId,
        String name,
        String description,
        SegmentStatus status,
        SegmentMatch match,
        List<SegmentRule> rules,
        long memberCount,
        Instant lastEvaluatedAt,
        Instant createdAt
) {
}
