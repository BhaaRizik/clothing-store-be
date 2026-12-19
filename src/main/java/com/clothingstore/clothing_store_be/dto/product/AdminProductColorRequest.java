package com.clothingstore.clothing_store_be.dto.product;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedText;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedTextKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record AdminProductColorRequest(
        @Schema(example = "light-blue", description = "Stable language-neutral color code, lowercase kebab-case")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Pattern(regexp = ValidationConstants.CATALOG_SLUG_REGEX, message = ValidationConstants.COLOR_CODE_MESSAGE)
        @Size(max = ValidationConstants.MAX_COLOR_FILTER_LENGTH, message = ValidationConstants.COLOR_CODE_MESSAGE)
        String code,
        @Schema(description = "Color name per supported language; every supported language is required")
        @NotNull @CatalogLocalizedText(kind = CatalogLocalizedTextKind.COLOR_NAME) Map<String, String> name,
        @Schema(example = "#9DB9D8", description = "Optional hex color")
        @Pattern(regexp = ValidationConstants.HEX_COLOR_REGEX, message = ValidationConstants.HEX_COLOR_MESSAGE)
        String hexCode) {
}
