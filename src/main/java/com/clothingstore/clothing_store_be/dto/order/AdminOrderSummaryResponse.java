package com.clothingstore.clothing_store_be.dto.order;

import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record AdminOrderSummaryResponse(
        String orderNumber,
        Instant createdAt,
        @Schema(description = "Customer full name; other contact data only in the order details") String contactName,
        FulfillmentMethod fulfillmentMethod,
        @Schema(description = "Sum of the item quantities") int itemCount,
        Money total,
        OrderPaymentStatus paymentStatus,
        OrderFulfillmentStatus fulfillmentStatus) {
}
