package com.clothingstore.clothing_store_be.model.payment;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentRequest(
        String checkoutPaymentId,
        BigDecimal amount,
        String currency,
        String returnUrl,
        Instant expiresAt) {
}
