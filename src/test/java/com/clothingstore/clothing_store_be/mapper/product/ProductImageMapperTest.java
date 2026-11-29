package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.dto.common.ImageResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductImageResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProductImageMapperTest {

    private static final Locale HEBREW = Locale.of("he");
    private static final I18nProperties I18N = new I18nProperties(List.of(HEBREW, Locale.ENGLISH, Locale.of("ar")),
            Locale.ENGLISH);

    private final ProductImageMapper productImageMapper = new ProductImageMapperImpl(new LocalizedTextMapperImpl());

    private final List<ProductImage> images = List.of(
            new ProductImage("u1", Map.of("en", "Front", "he", "חזית"), "white"),
            new ProductImage("u2", Map.of("en", "Back"), null));

    @Test
    void mapsAllImagesInOrderWithColorCodes() {
        assertThat(productImageMapper.toProductImageResponses(images, Locale.ENGLISH, I18N)).containsExactly(
                new ProductImageResponse("u1", "Front", "white"), new ProductImageResponse("u2", "Back", null));
    }

    @Test
    void altTextIsLocalizedWithEnglishFallback() {
        assertThat(productImageMapper.toProductImageResponses(images, HEBREW, I18N)).containsExactly(
                new ProductImageResponse("u1", "חזית", "white"), new ProductImageResponse("u2", "Back", null));
    }

    @Test
    void untaggedImageHasNullColor() {
        assertThat(productImageMapper.toProductImageResponse(new ProductImage("u3", null, null), Locale.ENGLISH, I18N))
                .isEqualTo(new ProductImageResponse("u3", null, null));
    }

    @Test
    void nullImagesMapToEmptyList() {
        assertThat(productImageMapper.toProductImageResponses(null, Locale.ENGLISH, I18N)).isNotNull().isEmpty();
    }

    @Test
    void primaryImageIsTheFirstImageWithoutColor() {
        assertThat(productImageMapper.toPrimaryImageResponse(images, HEBREW, I18N))
                .isEqualTo(new ImageResponse("u1", "חזית"));
    }

    @Test
    void primaryImageIsNullWhenImagesAreNullOrEmpty() {
        assertThat(productImageMapper.toPrimaryImageResponse(null, Locale.ENGLISH, I18N)).isNull();
        assertThat(productImageMapper.toPrimaryImageResponse(List.of(), Locale.ENGLISH, I18N)).isNull();
    }
}
