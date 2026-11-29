package com.clothingstore.clothing_store_be.dto.product;

import io.swagger.v3.oas.annotations.media.Schema;

public record ProductColorResponse(
        @Schema(example = "light-blue", description = "Stable language-neutral color code") String code,
        @Schema(example = "Light blue", description = "Color name in the resolved language") String name,
        String hexCode) {
}
