package com.clothingstore.clothing_store_be.dto.product;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record AdminProductVariantResponse(
        String id,
        String sku,
        @Schema(description = "Size, or null for one-size products") String size,
        AdminProductColorResponse color,
        int stockQuantity,
        boolean active,
        int displayOrder,
        Instant updatedAt) {
}
