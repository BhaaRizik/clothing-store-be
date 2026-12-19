package com.clothingstore.clothing_store_be.dto.product;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.validation.CatalogBrand;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedText;
import com.clothingstore.clothing_store_be.validation.CatalogLocalizedTextKind;
import com.clothingstore.clothing_store_be.validation.MaxProductImages;
import com.clothingstore.clothing_store_be.validation.CatalogSlug;
import com.clothingstore.clothing_store_be.validation.SalePriceBelowBasePrice;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@SalePriceBelowBasePrice
public record AdminProductCreateRequest(
        @Schema(example = "classic-oxford-shirt", description = "Lowercase kebab-case slug; cannot be changed later")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE) @CatalogSlug String slug,
        @Schema(description = "Name per supported language; every supported language is required")
        @NotNull @CatalogLocalizedText(kind = CatalogLocalizedTextKind.NAME) Map<String, String> name,
        @Schema(description = "Optional description per supported language")
        @CatalogLocalizedText(kind = CatalogLocalizedTextKind.DESCRIPTION) Map<String, String> description,
        @Schema(description = "Id of an existing category")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Pattern(regexp = ValidationConstants.OBJECT_ID_REGEX, message = ValidationConstants.CATEGORY_ID_FORMAT_MESSAGE)
        String categoryId,
        @Schema(description = "Optional brand") @CatalogBrand String brand,
        @Schema(description = "Images in display order; the first one is the primary image")
        @NotNull @MaxProductImages List<@NotNull @Valid AdminProductImageRequest> images,
        @Schema(example = "129.90", description = "Regular price, greater than 0 with at most 2 decimals")
        @NotNull
        @DecimalMin(value = ValidationConstants.MIN_PRODUCT_PRICE_EXCLUSIVE, inclusive = false)
        @DecimalMax(ValidationConstants.MAX_PRODUCT_PRICE)
        @Digits(integer = ValidationConstants.PRICE_INTEGER_DIGITS, fraction = ValidationConstants.PRICE_FRACTION_DIGITS,
                message = ValidationConstants.PRICE_DIGITS_MESSAGE)
        BigDecimal basePrice,
        @Schema(example = "99.90", description = "Optional sale price, lower than basePrice; null for no sale")
        @DecimalMin(value = ValidationConstants.MIN_PRODUCT_PRICE_EXCLUSIVE, inclusive = false)
        @DecimalMax(ValidationConstants.MAX_PRODUCT_PRICE)
        @Digits(integer = ValidationConstants.PRICE_INTEGER_DIGITS, fraction = ValidationConstants.PRICE_FRACTION_DIGITS,
                message = ValidationConstants.PRICE_DIGITS_MESSAGE)
        BigDecimal salePrice,
        @NotNull Boolean featured) {
}
