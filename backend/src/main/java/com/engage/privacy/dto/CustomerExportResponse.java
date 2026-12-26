package com.engage.privacy.dto;

import com.engage.consent.dto.ConsentResponse;
import com.engage.customer.dto.Customer360Response;
import com.engage.delivery.dto.DeliveryLogResponse;
import com.engage.event.dto.EventResponse;

import java.util.List;

public record CustomerExportResponse(
        Customer360Response profile,
        List<EventResponse> events,
        List<ConsentResponse> consents,
        List<DeliveryLogResponse> deliveries
) {
}
