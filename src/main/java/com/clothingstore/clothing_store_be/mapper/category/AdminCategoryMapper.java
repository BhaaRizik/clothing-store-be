package com.clothingstore.clothing_store_be.mapper.category;

import com.clothingstore.clothing_store_be.dto.category.AdminCategoryCreateRequest;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryResponse;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryUpdateRequest;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.category.CategoryDetailsUpdate;
import com.clothingstore.clothing_store_be.model.category.CategoryProductCount;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Mapper(componentModel = "spring")
public interface AdminCategoryMapper {

    @Mapping(target = "id", source = "category.id")
    @Mapping(target = "createdAt", source = "category.createdAt")
    @Mapping(target = "updatedAt", source = "category.updatedAt")
    @Mapping(target = "name", source = "category.name", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "description", source = "category.description", qualifiedByName = "toLocalizedTextOrEmpty")
    AdminCategoryResponse toAdminCategoryResponse(Category category, long productCount, long activeProductCount);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "parentId", ignore = true)
    @Mapping(target = "name", source = "createRequest.name", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "description", source = "createRequest.description", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "createdAt", source = "now")
    @Mapping(target = "updatedAt", source = "now")
    Category toCategory(AdminCategoryCreateRequest createRequest, Instant now);

    @Mapping(target = "name", source = "updateRequest.name", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "description", source = "updateRequest.description", qualifiedByName = "toLocalizedTextOrEmpty")
    @Mapping(target = "updatedAt", source = "now")
    CategoryDetailsUpdate toCategoryDetailsUpdate(AdminCategoryUpdateRequest updateRequest, Instant now);

    default List<AdminCategoryResponse> toAdminCategoryResponses(List<Category> categories,
            Map<String, CategoryProductCount> productCountsByCategoryId) {
        return Optional.ofNullable(categories)
                .orElseGet(List::of)
                .stream()
                .map(category -> {
                    Optional<CategoryProductCount> productCount =
                            Optional.ofNullable(productCountsByCategoryId.get(category.id()));
                    return toAdminCategoryResponse(category,
                            productCount.map(CategoryProductCount::productCount).orElse(0L),
                            productCount.map(CategoryProductCount::activeProductCount).orElse(0L));
                })
                .toList();
    }

    @Named("toLocalizedTextOrEmpty")
    default Map<String, String> toLocalizedTextOrEmpty(Map<String, String> localizedText) {
        return Optional.ofNullable(localizedText).orElseGet(Map::of);
    }
}
