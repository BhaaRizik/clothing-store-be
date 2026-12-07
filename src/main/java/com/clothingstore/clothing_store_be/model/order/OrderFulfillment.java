package com.clothingstore.clothing_store_be.model.order;

import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.util.Map;

public record OrderFulfillment(
        FulfillmentMethod method,
        OrderAddress address,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal fee,
        Map<String, String> pickupInstructions) {
}
