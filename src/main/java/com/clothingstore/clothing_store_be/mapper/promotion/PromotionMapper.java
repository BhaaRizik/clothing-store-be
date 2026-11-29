package com.clothingstore.clothing_store_be.mapper.promotion;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.constants.PromotionConstants;
import com.clothingstore.clothing_store_be.dto.promotion.PromotionResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.model.promotion.Promotion;
import org.mapstruct.Condition;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = LocalizedTextMapper.class)
public interface PromotionMapper {

    @Mapping(target = "ctaLabel", source = "ctaLabel", conditionQualifiedByName = "hasSafeCallToAction")
    @Mapping(target = "ctaUrl", source = "ctaUrl", conditionQualifiedByName = "hasSafeCallToAction")
    PromotionResponse toPromotionResponse(Promotion promotion, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    default List<PromotionResponse> toPromotionResponses(List<Promotion> promotions, @Context Locale locale,
            @Context I18nProperties i18nProperties) {
        return Optional.ofNullable(promotions)
                .orElseGet(List::of)
                .stream()
                .map(promotion -> toPromotionResponse(promotion, locale, i18nProperties))
                .toList();
    }

    @Condition
    @Named("hasSafeCallToAction")
    default boolean hasSafeCallToAction(Promotion promotion) {
        boolean hasLabel = Optional.ofNullable(promotion.ctaLabel())
                .map(Map::values)
                .stream()
                .flatMap(Collection::stream)
                .anyMatch(label -> Objects.nonNull(label) && !label.isBlank());
        boolean hasInternalUrl = Optional.ofNullable(promotion.ctaUrl())
                .filter(url -> PromotionConstants.INTERNAL_CTA_PATH_PATTERN.matcher(url).matches())
                .isPresent();
        return hasLabel && hasInternalUrl;
    }
}
