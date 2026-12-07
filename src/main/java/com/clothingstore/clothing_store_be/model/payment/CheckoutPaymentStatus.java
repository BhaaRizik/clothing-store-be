package com.clothingstore.clothing_store_be.model.payment;

public enum CheckoutPaymentStatus {
    PENDING,
    CONFIRMING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
    EXPIRED,
    REFUNDED
}
