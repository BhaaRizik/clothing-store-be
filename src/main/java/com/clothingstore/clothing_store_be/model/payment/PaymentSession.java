package com.clothingstore.clothing_store_be.model.payment;

public record PaymentSession(
        String providerPaymentId,
        String redirectUrl) {
}
