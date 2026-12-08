package com.clothingstore.clothing_store_be.model.order;

import java.time.Instant;

public record AdminOrderFilter(
        OrderFulfillmentStatus fulfillmentStatus,
        FulfillmentMethod fulfillmentMethod,
        String orderNumber,
        Instant createdFrom,
        Instant createdTo) {
}
