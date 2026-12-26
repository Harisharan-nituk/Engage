package com.engage.analytics.dto;


public record NamedCountResponse(String name, long count, long uniqueCustomers) {
}
