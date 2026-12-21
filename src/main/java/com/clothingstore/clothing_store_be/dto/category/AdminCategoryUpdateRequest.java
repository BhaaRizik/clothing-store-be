package com.clothingstore.clothing_store_be.dto.category;

import com.clothingstore.clothing_store_be.validation.CatalogImageUrl;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedText;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedTextKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.Map;

public record AdminCategoryUpdateRequest(
        @Schema(description = "Name per supported language; every supported language is required")
        @NotNull @CatalogLocalizedText(kind = CatalogLocalizedTextKind.NAME) Map<String, String> name,
        @Schema(description = "Optional description per supported language; omitted or null clears it")
        @CatalogLocalizedText(kind = CatalogLocalizedTextKind.DESCRIPTION) Map<String, String> description,
        @Schema(description = "https:// URL or a path under /images/; omitted or null removes the image")
        @CatalogImageUrl String imageUrl,
        @NotNull @PositiveOrZero Integer displayOrder) {
}
