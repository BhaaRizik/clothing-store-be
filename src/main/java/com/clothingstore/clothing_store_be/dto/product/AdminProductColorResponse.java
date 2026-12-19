package com.clothingstore.clothing_store_be.dto.product;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

public record AdminProductColorResponse(
        @Schema(example = "light-blue", description = "Stable language-neutral color code") String code,
        @Schema(description = "Color name in every stored language") Map<String, String> name,
        String hexCode) {
}
