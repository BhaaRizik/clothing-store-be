package com.clothingstore.clothing_store_be.dto.product;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record ProductFiltersResponse(
        @Schema(description = "Distinct in-stock sizes: configured apparel sizes first, then numeric sizes, then the rest")
        List<String> sizes,
        @Schema(description = "Distinct in-stock colors ordered by localized name") List<ProductColorOptionResponse> colors,
        @Schema(nullable = true, description = "Displayed price range, null when no product matches")
        PriceRangeResponse priceRange) {
}
