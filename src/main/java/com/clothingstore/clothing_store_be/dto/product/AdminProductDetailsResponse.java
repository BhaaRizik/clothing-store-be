package com.clothingstore.clothing_store_be.dto.product;

import com.clothingstore.clothing_store_be.dto.common.Money;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AdminProductDetailsResponse(
        String id,
        String slug,
        @Schema(description = "Name in every stored language") Map<String, String> name,
        @Schema(description = "Description in every stored language") Map<String, String> description,
        String categoryId,
        String brand,
        @Schema(description = "Images in display order; the first one is the primary image")
        List<AdminProductImageResponse> images,
        Money basePrice,
        @Schema(description = "Sale price, or null when the product is not on sale") Money salePrice,
        boolean active,
        boolean featured,
        Instant createdAt,
        Instant updatedAt,
        @Schema(description = "All variants, active or not, sorted by displayOrder and then id")
        List<AdminProductVariantResponse> variants) {
}
