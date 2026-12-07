package com.clothingstore.clothing_store_be.dto.checkout;

import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import io.swagger.v3.oas.annotations.media.Schema;

public record FulfillmentOptionResponse(
        FulfillmentMethod method,
        @Schema(description = "Fee charged for this method; 0.00 when free") Money fee,
        @Schema(description = "Pickup instructions in the resolved language; null for delivery") String instructions) {
}
