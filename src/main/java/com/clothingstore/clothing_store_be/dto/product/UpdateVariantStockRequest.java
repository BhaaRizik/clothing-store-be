package com.clothingstore.clothing_store_be.dto.product;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record UpdateVariantStockRequest(
        @Schema(example = "12", description = "New stock, at least 0")
        @NotNull @PositiveOrZero Integer stockQuantity,
        @Schema(example = "10", description = "The stock shown to the admin when the edit started")
        @NotNull @PositiveOrZero Integer expectedStockQuantity) {
}
