package com.clothingstore.clothing_store_be.dto.product;

import com.clothingstore.clothing_store_be.dto.common.Money;
import io.swagger.v3.oas.annotations.media.Schema;

public record PriceRangeResponse(
        @Schema(description = "Lowest displayed price, the sale price when set, otherwise the base price") Money min,
        @Schema(description = "Highest displayed price, the sale price when set, otherwise the base price") Money max) {
}
