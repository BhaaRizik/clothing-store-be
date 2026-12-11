package com.clothingstore.clothing_store_be.dto.account;

import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record CustomerOrderSummaryResponse(
        @Schema(example = "CS-20261204-K7M2QX")
        String orderNumber,
        Instant createdAt,
        Money total,
        @Schema(description = "Sum of the quantities of all order lines", example = "3")
        int itemCount,
        OrderPaymentStatus paymentStatus,
        OrderFulfillmentStatus fulfillmentStatus) {
}
