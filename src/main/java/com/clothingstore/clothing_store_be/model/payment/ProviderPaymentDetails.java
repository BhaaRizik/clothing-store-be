package com.clothingstore.clothing_store_be.model.payment;

import java.math.BigDecimal;

public record ProviderPaymentDetails(
        ProviderPaymentStatus status,
        BigDecimal amount,
        String currency) {
}
