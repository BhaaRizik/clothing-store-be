package com.clothingstore.clothing_store_be.dto.product;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.validation.AllowedVariantSize;
import com.clothingstore.clothing_store_be.validation.CatalogSku;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record AdminProductVariantCreateRequest(
        @Schema(example = "MEN-OXF-BLU-M", description = "Unique SKU: uppercase letters and digits in hyphen-separated groups")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE) @CatalogSku String sku,
        @Schema(example = "M", description = "One of the configured sizes, or null for one-size products")
        @AllowedVariantSize String size,
        @NotNull @Valid AdminProductColorRequest color,
        @Schema(example = "10", description = "Initial stock, at least 0")
        @NotNull @PositiveOrZero Integer stockQuantity,
        @NotNull @PositiveOrZero Integer displayOrder,
        @NotNull Boolean active) {
}
