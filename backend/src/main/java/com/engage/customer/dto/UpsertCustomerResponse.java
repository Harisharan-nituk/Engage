package com.engage.customer.dto;

public record UpsertCustomerResponse(
        CustomerSummaryResponse customer,
        boolean created,
        boolean conflict,
        String conflictId
) {
}
