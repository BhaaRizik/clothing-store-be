package com.clothingstore.clothing_store_be.dto.checkout;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record CheckoutOptionsResponse(
        @Schema(description = "Enabled fulfillment methods") List<FulfillmentOptionResponse> fulfillmentMethods,
        @Schema(example = "ILS", description = "ISO 4217 currency code of every amount") String currency,
        @Schema(example = "mock", description = "Name of the active payment provider") String paymentProvider) {
}
