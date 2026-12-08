package com.clothingstore.clothing_store_be.dto.order;

public record AdminOrderPaymentResponse(
        String provider,
        String providerPaymentId) {
}
