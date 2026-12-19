package com.clothingstore.clothing_store_be.model.product;

import java.time.Instant;

public record ProductVariantDetailsUpdate(
        String sku,
        String size,
        ProductColor color,
        int displayOrder,
        Instant updatedAt) {
}
