package com.clothingstore.clothing_store_be.dto.product;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.validation.CatalogImageUrl;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedText;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedTextKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record AdminProductImageRequest(
        @Schema(example = "/images/catalog/men-classic-oxford-shirt.svg",
                description = "https:// URL or a path under /images/")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE) @CatalogImageUrl String url,
        @Schema(description = "Optional alternative text per supported language")
        @CatalogLocalizedText(kind = CatalogLocalizedTextKind.IMAGE_ALT) Map<String, String> alt,
        @Schema(example = "light-blue", description = "Optional code of the variant color shown in the image")
        @Pattern(regexp = ValidationConstants.CATALOG_SLUG_REGEX, message = ValidationConstants.COLOR_CODE_MESSAGE)
        @Size(max = ValidationConstants.MAX_COLOR_FILTER_LENGTH, message = ValidationConstants.COLOR_CODE_MESSAGE)
        String color) {
}
