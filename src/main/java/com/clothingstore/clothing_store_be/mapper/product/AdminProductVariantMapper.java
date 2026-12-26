package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.dto.product.AdminProductColorRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductColorResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantUpdateRequest;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.model.product.ProductVariantDetailsUpdate;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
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

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "productId", source = "productId")
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    ProductVariant toProductVariant(String productId, AdminProductVariantCreateRequest createRequest, Instant now);

    @Mapping(target = "updatedAt", source = "now")
    ProductVariantDetailsUpdate toProductVariantDetailsUpdate(AdminProductVariantUpdateRequest updateRequest,
            Instant now);

    @Mapping(target = "name", source = "name", qualifiedByName = "toLocalizedTextOrEmpty")
    ProductColor toProductColor(AdminProductColorRequest colorRequest);

    default List<AdminProductVariantResponse> toAdminProductVariantResponses(List<ProductVariant> productVariants) {
        return Optional.ofNullable(productVariants)
                .orElseGet(List::of)
                .stream()
                .map(this::toAdminProductVariantResponse)
                .toList();
    }
}
