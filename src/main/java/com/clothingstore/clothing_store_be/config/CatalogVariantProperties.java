package com.clothingstore.clothing_store_be.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties("app.catalog.variants")
public record CatalogVariantProperties(
        @NotEmpty List<@NotBlank String> allowedSizes,
        @Positive int maxSkuLength,
        @Positive int maxStockQuantity) {
}
