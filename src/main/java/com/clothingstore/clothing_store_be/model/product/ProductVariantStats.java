package com.clothingstore.clothing_store_be.model.product;

import org.springframework.data.annotation.Id;

public record ProductVariantStats(
        @Id String productId,
        int variantCount,
        long totalStock) {
}
