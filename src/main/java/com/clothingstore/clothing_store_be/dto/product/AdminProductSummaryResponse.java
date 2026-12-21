package com.clothingstore.clothing_store_be.dto.product;

import com.clothingstore.clothing_store_be.dto.common.Money;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record AdminProductSummaryResponse(
        String id,
        String slug,
        @Schema(description = "Name in the resolved language") String name,
        String categoryId,
        @Schema(description = "Category name in the resolved language, or null if the category is missing")
        String categoryName,
        Money basePrice,
        @Schema(description = "Sale price, or null when the product is not on sale") Money salePrice,
        boolean active,
        boolean featured,
        @Schema(description = "Number of variants, active or not") int variantCount,
        @Schema(description = "Sum of the stock of all variants, active or not") long totalStock,
        Instant updatedAt) {
}
