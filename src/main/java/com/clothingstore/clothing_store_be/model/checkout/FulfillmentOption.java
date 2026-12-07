package com.clothingstore.clothing_store_be.model.checkout;

import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;

import java.math.BigDecimal;
import java.util.Map;

public record FulfillmentOption(
        FulfillmentMethod method,
        BigDecimal fee,
        Map<String, String> instructions) {
}
