package com.clothingstore.clothing_store_be.dto.checkout;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record CheckoutPaymentResponse(
        @Schema(description = "Checkout payment id used to poll the status") String paymentId,
        @Schema(description = "Secret bearer token; send it in the X-Checkout-Token header when polling") String accessToken,
        ClientPaymentStatus status,
        @Schema(description = "Provider page the browser must be sent to") String redirectUrl,
        @Schema(description = "Moment after which the payment can no longer be completed") Instant expiresAt) {
}
