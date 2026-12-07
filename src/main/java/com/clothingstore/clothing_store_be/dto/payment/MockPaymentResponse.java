package com.clothingstore.clothing_store_be.dto.payment;

import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.model.payment.ProviderPaymentStatus;

import java.time.Instant;

public record MockPaymentResponse(
        Money amount,
        ProviderPaymentStatus status,
        Instant expiresAt) {
}
