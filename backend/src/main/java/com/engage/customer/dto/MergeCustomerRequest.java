package com.engage.customer.dto;

import jakarta.validation.constraints.NotBlank;

public record MergeCustomerRequest(@NotBlank String sourceCustomerId) {
}
