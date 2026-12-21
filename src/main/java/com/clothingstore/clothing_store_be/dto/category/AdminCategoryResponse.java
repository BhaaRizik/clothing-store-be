package com.clothingstore.clothing_store_be.dto.category;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

public record AdminCategoryResponse(
        String id,
        String slug,
        @Schema(description = "Name in every stored language") Map<String, String> name,
        @Schema(description = "Description in every stored language") Map<String, String> description,
        String imageUrl,
        int displayOrder,
        boolean active,
        @Schema(description = "Number of products in the category, active or not") long productCount,
        @Schema(description = "Number of active products in the category") long activeProductCount,
        Instant createdAt,
        Instant updatedAt) {
}
