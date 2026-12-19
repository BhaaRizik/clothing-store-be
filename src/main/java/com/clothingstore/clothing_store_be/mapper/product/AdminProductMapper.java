package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductDetailsResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductImageRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductImageResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductSummaryResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductUpdateRequest;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.product.AdminProductFilter;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductDetailsUpdate;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.model.product.ProductVariantStats;
import org.mapstruct.BeanMapping;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.NullValueMappingStrategy;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {MoneyMapper.class, LocalizedTextMapper.class, ProductFilterMapper.class,
                AdminProductVariantMapper.class})
public interface AdminProductMapper {

    @BeanMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    @Mapping(target = "searchTerm", source = "q", qualifiedByName = "toSearchTerm")
    AdminProductFilter toAdminProductFilter(String q, String categoryId, Boolean active);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", constant = "false")
    @Mapping(target = "name", source = "createRequest.name", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "description", source = "createRequest.description", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    Product toProduct(AdminProductCreateRequest createRequest, Instant now);

    @Mapping(target = "name", source = "updateRequest.name", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "description", source = "updateRequest.description", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "updatedAt", source = "now")
    ProductDetailsUpdate toProductDetailsUpdate(AdminProductUpdateRequest updateRequest, Instant now);

    @Mapping(target = "id", source = "product.id")
    @Mapping(target = "slug", source = "product.slug")
    @Mapping(target = "name", source = "product.name", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "description", source = "product.description", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "categoryId", source = "product.categoryId")
    @Mapping(target = "brand", source = "product.brand")
    @Mapping(target = "images", source = "product.images", qualifiedByName = "toAdminProductImageResponses")
    @Mapping(target = "basePrice", source = "product.basePrice")
    @Mapping(target = "salePrice", source = "product.salePrice")
    @Mapping(target = "active", source = "product.active")
    @Mapping(target = "featured", source = "product.featured")
    @Mapping(target = "createdAt", source = "product.createdAt")
    @Mapping(target = "updatedAt", source = "product.updatedAt")
    @Mapping(target = "variants", source = "variants")
    AdminProductDetailsResponse toAdminProductDetailsResponse(Product product, List<ProductVariant> variants,
            @Context StoreProperties storeProperties);

    @Mapping(target = "id", source = "product.id")
    @Mapping(target = "slug", source = "product.slug")
    @Mapping(target = "name", source = "product.name")
    @Mapping(target = "categoryId", source = "product.categoryId")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "basePrice", source = "product.basePrice")
    @Mapping(target = "salePrice", source = "product.salePrice")
    @Mapping(target = "active", source = "product.active")
    @Mapping(target = "featured", source = "product.featured")
    @Mapping(target = "variantCount", source = "variantStats.variantCount", defaultValue = "0")
    @Mapping(target = "totalStock", source = "variantStats.totalStock", defaultValue = "0L")
    @Mapping(target = "updatedAt", source = "product.updatedAt")
    AdminProductSummaryResponse toAdminProductSummaryResponse(Product product, Category category,
            ProductVariantStats variantStats, @Context StoreProperties storeProperties, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    @Mapping(target = "items", source = "items")
    @Mapping(target = "page", source = "productPage.number")
    @Mapping(target = "size", source = "productPage.size")
    @Mapping(target = "totalItems", source = "productPage.totalElements")
    @Mapping(target = "totalPages", source = "productPage.totalPages")
    PageResponse<AdminProductSummaryResponse> toAdminProductSummaryPage(Page<Product> productPage,
            List<AdminProductSummaryResponse> items);

    default PageResponse<AdminProductSummaryResponse> toAdminProductSummaryPageResponse(Page<Product> productPage,
            Map<String, Category> categoriesById, Map<String, ProductVariantStats> variantStatsByProductId,
            @Context StoreProperties storeProperties, @Context Locale locale, @Context I18nProperties i18nProperties) {
        List<AdminProductSummaryResponse> items = Optional.ofNullable(productPage.getContent())
                .orElseGet(List::of)
                .stream()
                .map(product -> toAdminProductSummaryResponse(product,
                        Optional.ofNullable(product.categoryId()).map(categoriesById::get).orElse(null),
                        variantStatsByProductId.get(product.id()), storeProperties, locale, i18nProperties))
                .toList();
        return toAdminProductSummaryPage(productPage, items);
    }

    @Mapping(target = "alt", source = "alt", qualifiedByName = "toLocalizedTextOrEmpty")
    ProductImage toProductImage(AdminProductImageRequest imageRequest);

    @Mapping(target = "alt", source = "alt", qualifiedByName = "toLocalizedTextOrEmpty")
    AdminProductImageResponse toAdminProductImageResponse(ProductImage productImage);

    @Named("toAdminProductImageResponses")
    default List<AdminProductImageResponse> toAdminProductImageResponses(List<ProductImage> productImages) {
        return Optional.ofNullable(productImages)
                .orElseGet(List::of)
                .stream()
                .map(this::toAdminProductImageResponse)
                .toList();
    }
}
