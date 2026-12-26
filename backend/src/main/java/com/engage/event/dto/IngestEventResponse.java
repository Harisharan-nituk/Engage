package com.engage.event.dto;

public record IngestEventResponse(
        EventResponse event,
        boolean duplicate,
        boolean createdCustomer,
        boolean conflict,
        String conflictId
) {
}
