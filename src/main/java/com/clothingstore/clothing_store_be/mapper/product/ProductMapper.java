package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductCardResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductDetailsResponse;
import com.clothingstore.clothing_store_be.mapper.category.CategoryMapper;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {MoneyMapper.class, LocalizedTextMapper.class, ProductImageMapper.class, CategoryMapper.class,
                ProductVariantMapper.class})
public interface ProductMapper {

    @Mapping(target = "price", source = "basePrice")
    @Mapping(target = "primaryImage", source = "images", qualifiedByName = "toPrimaryImageResponse")
    ProductCardResponse toProductCardResponse(Product product, @Context StoreProperties storeProperties,
            @Context Locale locale, @Context I18nProperties i18nProperties);

    @Mapping(target = "id", source = "product.id")
    @Mapping(target = "slug", source = "product.slug")
    @Mapping(target = "name", source = "product.name")
    @Mapping(target = "description", source = "product.description")
    @Mapping(target = "brand", source = "product.brand")
    @Mapping(target = "images", source = "product.images")
    @Mapping(target = "price", source = "product.basePrice")
    @Mapping(target = "salePrice", source = "product.salePrice")
    @Mapping(target = "category", source = "category")
    @Mapping(target = "variants", source = "variants")
    ProductDetailsResponse toProductDetailsResponse(Product product, Category category, List<ProductVariant> variants,
            @Context StoreProperties storeProperties, @Context Locale locale, @Context I18nProperties i18nProperties);

    @Mapping(target = "items", source = ".", qualifiedByName = "toProductCardItems")
    @Mapping(target = "page", source = "number")
    @Mapping(target = "size", source = "size")
    @Mapping(target = "totalItems", source = "totalElements")
    @Mapping(target = "totalPages", source = "totalPages")
    PageResponse<ProductCardResponse> toProductCardPageResponse(Page<Product> productPage,
            @Context StoreProperties storeProperties, @Context Locale locale, @Context I18nProperties i18nProperties);

    @Named("toProductCardItems")
    default List<ProductCardResponse> toProductCardItems(Page<Product> productPage,
            @Context StoreProperties storeProperties, @Context Locale locale, @Context I18nProperties i18nProperties) {
        return Optional.ofNullable(productPage.getContent())
                .orElseGet(List::of)
                .stream()
                .map(product -> toProductCardResponse(product, storeProperties, locale, i18nProperties))
                .toList();
    }
}
