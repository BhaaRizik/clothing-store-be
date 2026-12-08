package com.clothingstore.clothing_store_be.dto.order;

import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateOrderFulfillmentStatusRequest(
        @NotNull OrderFulfillmentStatus status,
        @Schema(description = "The version from the order details the admin is looking at")
        @NotNull @PositiveOrZero Long version) {
}
