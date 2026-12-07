package com.clothingstore.clothing_store_be.dto.checkout;

import io.swagger.v3.oas.annotations.media.Schema;

public record CheckoutPaymentStatusResponse(
        ClientPaymentStatus status,
        @Schema(description = "Set when status is SUCCEEDED") String orderNumber,
        @Schema(description = "Secret bearer token for GET /orders/{orderNumber}; set only when status is SUCCEEDED")
        String orderAccessToken) {
}
