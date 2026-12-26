package com.clothingstore.clothing_store_be.dto.product;

import io.swagger.v3.oas.annotations.media.Schema;

public record ProductColorOptionResponse(
        @Schema(example = "light-blue", description = "Stable language-neutral color code, used as a colors filter value")
        String code,
        @Schema(example = "Light blue", description = "Color name in the resolved language") String name,
        @Schema(example = "#ADD8E6", description = "Swatch color, null when the color has no single swatch")
        String hexCode) {
}
