package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.dto.common.ImageResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductImageResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Named;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = LocalizedTextMapper.class)
public interface ProductImageMapper {

    ImageResponse toImageResponse(ProductImage productImage, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    ProductImageResponse toProductImageResponse(ProductImage productImage, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    default List<ProductImageResponse> toProductImageResponses(List<ProductImage> productImages,
            @Context Locale locale, @Context I18nProperties i18nProperties) {
        return Optional.ofNullable(productImages)
                .orElseGet(List::of)
                .stream()
                .map(productImage -> toProductImageResponse(productImage, locale, i18nProperties))
                .toList();
    }

    @Named("toPrimaryImageResponse")
    default ImageResponse toPrimaryImageResponse(List<ProductImage> productImages, @Context Locale locale,
            @Context I18nProperties i18nProperties) {
        return Optional.ofNullable(productImages)
                .flatMap(images -> images.stream().findFirst())
                .map(productImage -> toImageResponse(productImage, locale, i18nProperties))
                .orElse(null);
    }
}
