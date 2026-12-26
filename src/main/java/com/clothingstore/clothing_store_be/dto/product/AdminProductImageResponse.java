package com.clothingstore.clothing_store_be.dto.product;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

public record AdminProductImageResponse(
        String url,
        @Schema(description = "Alternative text in every stored language") Map<String, String> alt,
        @Schema(example = "light-blue", description = "Code of the variant color shown in the image, or null")
        String color) {
}
