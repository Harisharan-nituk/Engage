package com.engage.customer.dto;

public record ImportCustomersResponse(
        int received,
        int created,
        int updated,
        int conflicts
) {
}
