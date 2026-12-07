package com.clothingstore.clothing_store_be.dto.order;

import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;

import java.time.Instant;
import java.util.List;

public record OrderResponse(
        String orderNumber,
        Instant createdAt,
        List<OrderItemResponse> items,
        Money subtotal,
        Money deliveryFee,
        Money total,
        OrderFulfillmentResponse fulfillment,
        String contactName,
        OrderPaymentStatus paymentStatus) {
}
