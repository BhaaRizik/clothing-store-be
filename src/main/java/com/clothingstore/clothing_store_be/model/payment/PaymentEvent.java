package com.clothingstore.clothing_store_be.model.payment;

import java.time.Instant;

public record PaymentEvent(
        String eventId,
        String providerPaymentId,
        PaymentOutcome outcome,
        Instant occurredAt) {
}
