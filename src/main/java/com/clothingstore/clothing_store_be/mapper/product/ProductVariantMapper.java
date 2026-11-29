package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.dto.product.ProductColorResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductVariantResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = LocalizedTextMapper.class)
public interface ProductVariantMapper {

    @Mapping(target = "available", source = "stockQuantity", qualifiedByName = "isInStock")
    ProductVariantResponse toProductVariantResponse(ProductVariant productVariant, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    ProductColorResponse toProductColorResponse(ProductColor productColor, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    default List<ProductVariantResponse> toProductVariantResponses(List<ProductVariant> productVariants,
            @Context Locale locale, @Context I18nProperties i18nProperties) {
        return Optional.ofNullable(productVariants)
                .orElseGet(List::of)
                .stream()
                .map(productVariant -> toProductVariantResponse(productVariant, locale, i18nProperties))
                .toList();
    }

    @Named("isInStock")
    default boolean isInStock(Integer stockQuantity) {
        return Optional.ofNullable(stockQuantity).filter(quantity -> quantity > 0).isPresent();
    }
}
