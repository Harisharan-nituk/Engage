package com.engage.delivery.dto;

import com.engage.delivery.enums.DeliveryStatus;

public record DeliveryResult(
        boolean attempted,
        DeliveryStatus status,
        String destination,
        String providerMessageId,
        String error
) {
    public static DeliveryResult skipped(String reason) {
        return new DeliveryResult(false, DeliveryStatus.SKIPPED, null, null, reason);
    }

    public static DeliveryResult sent(String destination, String providerMessageId) {
        return new DeliveryResult(true, DeliveryStatus.SENT, destination, providerMessageId, null);
    }

    public static DeliveryResult failed(String destination, String error) {
        return new DeliveryResult(true, DeliveryStatus.FAILED, destination, null, error);
    }
}
