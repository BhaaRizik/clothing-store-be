package com.clothingstore.clothing_store_be.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.catalog.content")
public record CatalogContentProperties(
        @Positive int maxNameLength,
        @Positive int maxDescriptionLength,
        @Positive int maxImageUrlLength,
        @Positive int maxBrandLength,
        @Positive int maxImageAltLength,
        @Positive int maxImagesPerProduct) {
}
