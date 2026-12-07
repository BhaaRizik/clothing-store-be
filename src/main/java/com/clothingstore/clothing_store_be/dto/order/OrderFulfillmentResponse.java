package com.clothingstore.clothing_store_be.dto.order;

import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import io.swagger.v3.oas.annotations.media.Schema;

public record OrderFulfillmentResponse(
        FulfillmentMethod method,
        @Schema(description = "Delivery address; null for pickup") OrderAddressResponse address,
        @Schema(description = "Pickup instructions in the resolved language; null for delivery") String pickupInstructions) {
}
