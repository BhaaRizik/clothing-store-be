package com.clothingstore.clothing_store_be.dto.checkout;

import com.clothingstore.clothing_store_be.validation.EnabledFulfillmentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CheckoutQuoteRequest(
        @Schema(example = "DELIVERY", description = "One of the enabled methods from GET /checkout/options")
        @NotNull @EnabledFulfillmentMethod String fulfillmentMethod) {
}
