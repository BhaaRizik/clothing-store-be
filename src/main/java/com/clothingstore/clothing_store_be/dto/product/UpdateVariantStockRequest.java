package com.clothingstore.clothing_store_be.dto.product;

import com.clothingstore.clothing_store_be.validation.MaxStockQuantity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateVariantStockRequest(
        @Schema(example = "12", description = "New stock, from 0 to the configured maximum")
        @NotNull @PositiveOrZero @MaxStockQuantity Integer stockQuantity,
        @Schema(example = "10", description = "The stock shown to the admin when the edit started")
        @NotNull @PositiveOrZero @MaxStockQuantity Integer expectedStockQuantity) {
}
