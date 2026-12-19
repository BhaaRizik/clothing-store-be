package com.clothingstore.clothing_store_be.dto.category;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.validation.CatalogImageUrl;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedText;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedTextKind;
import com.clothingstore.clothing_store_be.validation.CatalogSlug;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.Map;

public record AdminCategoryCreateRequest(
        @Schema(example = "women", description = "Lowercase kebab-case slug; cannot be changed later")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE) @CatalogSlug String slug,
        @Schema(description = "Name per supported language; every supported language is required")
        @NotNull @CatalogLocalizedText(kind = CatalogLocalizedTextKind.NAME) Map<String, String> name,
        @Schema(description = "Optional description per supported language")
        @CatalogLocalizedText(kind = CatalogLocalizedTextKind.DESCRIPTION) Map<String, String> description,
        @Schema(example = "/images/catalog/category-women.svg", description = "https:// URL or a path under /images/")
        @CatalogImageUrl String imageUrl,
        @NotNull @PositiveOrZero Integer displayOrder,
        @NotNull Boolean active) {
}
