package com.engage.customer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Map;

public record UpsertCustomerRequest(
        @Size(max = 120) String customerId,
        @Size(max = 120) String externalId,
        @Size(max = 120) String anonymousId,
        @Email @Size(max = 160) String email,
        @Size(max = 32) String phone,
        @Size(max = 80) String firstName,
        @Size(max = 80) String lastName,
        @Size(max = 40) String gender,
        LocalDate dateOfBirth,
        @Size(max = 80) String country,
        @Size(max = 80) String city,
        @Size(max = 40) String language,
        Map<String, Object> customAttributes
) {
}
