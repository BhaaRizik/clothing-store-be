package com.clothingstore.clothing_store_be.model.product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record ProductDetailsUpdate(
        Map<String, String> name,
        Map<String, String> description,
        String categoryId,
        String brand,
        BigDecimal basePrice,
        BigDecimal salePrice,
        boolean featured,
        Instant updatedAt) {
}
