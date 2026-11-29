package com.clothingstore.clothing_store_be.mapper.category;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.dto.category.CategoryReferenceResponse;
import com.clothingstore.clothing_store_be.dto.category.CategoryResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.model.category.Category;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;

import java.util.List;
import java.util.Locale;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = LocalizedTextMapper.class)
public interface CategoryMapper {

    CategoryResponse toCategoryResponse(Category category, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    List<CategoryResponse> toCategoryResponses(List<Category> categories, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    CategoryReferenceResponse toCategoryReferenceResponse(Category category, @Context Locale locale,
            @Context I18nProperties i18nProperties);
}
