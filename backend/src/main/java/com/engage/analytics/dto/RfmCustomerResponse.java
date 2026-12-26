package com.engage.analytics.dto;

public record RfmCustomerResponse(
        String customerId,
        int recencyDays,
        int frequency,
        double monetary,
        int recencyScore,
        int frequencyScore,
        int monetaryScore,
        String segment
) {
}
