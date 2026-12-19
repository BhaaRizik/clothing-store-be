package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.dto.product.AdminProductColorResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.Optional;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = LocalizedTextMapper.class)
public interface AdminProductVariantMapper {

    @Mapping(target = "stockQuantity", source = "stockQuantity", defaultValue = "0")
    @Mapping(target = "active", source = "active", defaultValue = "false")
    @Mapping(target = "displayOrder", source = "displayOrder", defaultValue = "0")
    AdminProductVariantResponse toAdminProductVariantResponse(ProductVariant productVariant);

    @Mapping(target = "name", source = "name", qualifiedByName = "toLocalizedTextOrEmpty")
    AdminProductColorResponse toAdminProductColorResponse(ProductColor productColor);

    default List<AdminProductVariantResponse> toAdminProductVariantResponses(List<ProductVariant> productVariants) {
        return Optional.ofNullable(productVariants)
                .orElseGet(List::of)
                .stream()
                .map(this::toAdminProductVariantResponse)
                .toList();
    }
}
