package com.clothingstore.clothing_store_be.dto.order;

import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

public record AdminOrderDetailsResponse(
        String orderNumber,
        Instant createdAt,
        Instant updatedAt,
        @Schema(description = "Send back unchanged when updating the fulfillment status") long version,
        AdminOrderContactResponse contact,
        OrderFulfillmentResponse fulfillment,
        List<AdminOrderItemResponse> items,
        Money subtotal,
        Money discountTotal,
        Money deliveryFee,
        Money total,
        OrderPaymentStatus paymentStatus,
        OrderFulfillmentStatus fulfillmentStatus,
        AdminOrderPaymentResponse payment,
        @Schema(description = "Statuses the order may move to next; empty when the current status is final")
        List<OrderFulfillmentStatus> allowedNextStatuses) {
}
