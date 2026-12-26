package com.engage.segment.dto;

public record SegmentMemberResponse(
        String customerId,
        String email,
        String phone,
        String firstName,
        String lastName,
        String city
) {
}
