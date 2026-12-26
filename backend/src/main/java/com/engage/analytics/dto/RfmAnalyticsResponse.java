package com.engage.analytics.dto;

import java.util.List;

public record RfmAnalyticsResponse(
        String purchaseEventName,
        int customersWithPurchases,
        List<NamedCountResponse> segments,
        List<RfmCustomerResponse> customers
) {
}
