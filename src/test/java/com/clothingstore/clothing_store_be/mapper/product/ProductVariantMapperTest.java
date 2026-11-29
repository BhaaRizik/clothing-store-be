package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.dto.product.ProductColorResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductVariantResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProductVariantMapperTest {

    private static final Locale HEBREW = Locale.of("he");
    private static final I18nProperties I18N = new I18nProperties(List.of(HEBREW, Locale.ENGLISH, Locale.of("ar")),
            Locale.ENGLISH);

    private final ProductVariantMapper productVariantMapper = new ProductVariantMapperImpl(new LocalizedTextMapperImpl());

    private static ProductVariant variant(String id, String size, ProductColor color, Integer stockQuantity) {
        return new ProductVariant(id, "product-1", "SKU-" + id, size, color, stockQuantity, true, 10,
                Instant.EPOCH, Instant.EPOCH);
    }

    @ParameterizedTest
    @CsvSource({"0, false", "1, true", "25, true", "-1, false"})
    void availabilityIsTrueOnlyWhenStockIsPositive(int stockQuantity, boolean expectedAvailable) {
        ProductVariantResponse response = productVariantMapper.toProductVariantResponse(
                variant("v1", "M", new ProductColor("blue", Map.of("en", "Blue"), "#1E3A8A"), stockQuantity), Locale.ENGLISH, I18N);

        assertThat(response.available()).isEqualTo(expectedAvailable);
    }

    @Test
    void missingStockQuantityIsUnavailable() {
        assertThat(productVariantMapper.toProductVariantResponse(variant("v1", "M", null, null), Locale.ENGLISH, I18N).available()).isFalse();
    }

    @Test
    void variantWithMissingStockActiveAndDisplayOrderStillMaps() {
        ProductVariant bareVariant = new ProductVariant("v1", "product-1", "SKU-v1", null, null, null, null, null,
                null, null);

        assertThat(productVariantMapper.toProductVariantResponse(bareVariant, Locale.ENGLISH, I18N))
                .isEqualTo(new ProductVariantResponse("v1", null, null, false));
    }

    @Test
    void mapsIdSizeAndColor() {
        assertThat(productVariantMapper.toProductVariantResponse(variant("v1", "XL", new ProductColor("blue", Map.of("en", "Blue"), "#1E3A8A"), 4), Locale.ENGLISH, I18N))
                .isEqualTo(new ProductVariantResponse("v1", "XL", new ProductColorResponse("blue", "Blue", "#1E3A8A"), true));
    }

    @Test
    void colorKeepsItsCodeAndLocalizesItsNameWithEnglishFallback() {
        ProductColor lightBlue = new ProductColor("light-blue", Map.of("en", "Light blue", "he", "תכלת"), "#9DB9D8");

        assertThat(productVariantMapper.toProductColorResponse(lightBlue, HEBREW, I18N))
                .isEqualTo(new ProductColorResponse("light-blue", "תכלת", "#9DB9D8"));
        assertThat(productVariantMapper.toProductColorResponse(lightBlue, Locale.of("ar"), I18N))
                .isEqualTo(new ProductColorResponse("light-blue", "Light blue", "#9DB9D8"));
    }

    @Test
    void nullColorMapsToNullColor() {
        assertThat(productVariantMapper.toProductVariantResponse(variant("v1", "M", null, 2), Locale.ENGLISH, I18N).color()).isNull();
    }

    @Test
    void colorWithoutHexCodeKeepsNameAndNullHexCode() {
        assertThat(productVariantMapper.toProductVariantResponse(variant("v1", "M", new ProductColor("floral-print", Map.of("en", "Floral print"), null), 2), Locale.ENGLISH, I18N)
                .color()).isEqualTo(new ProductColorResponse("floral-print", "Floral print", null));
    }

    @Test
    void nullSizeMapsToNullSize() {
        assertThat(productVariantMapper.toProductVariantResponse(variant("v1", null, new ProductColor("black", Map.of("en", "Black"), "#000000"), 2), Locale.ENGLISH, I18N)
                .size()).isNull();
    }

    @Test
    void nullVariantListMapsToEmptyList() {
        assertThat(productVariantMapper.toProductVariantResponses(null, Locale.ENGLISH, I18N)).isNotNull().isEmpty();
    }

    @Test
    void variantListKeepsOrder() {
        List<ProductVariantResponse> responses = productVariantMapper.toProductVariantResponses(List.of(
                variant("v2", "S", null, 0), variant("v1", "M", null, 3)), Locale.ENGLISH, I18N);

        assertThat(responses).extracting(ProductVariantResponse::id).containsExactly("v2", "v1");
    }
}
