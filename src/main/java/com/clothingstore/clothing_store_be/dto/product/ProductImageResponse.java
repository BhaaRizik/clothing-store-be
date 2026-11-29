package com.clothingstore.clothing_store_be.dto.product;

import io.swagger.v3.oas.annotations.media.Schema;

public record ProductImageResponse(
        String url,
        String alt,
        @Schema(example = "light-blue", description = "Code of the variant color shown in the image, or null")
        String color) {
}
