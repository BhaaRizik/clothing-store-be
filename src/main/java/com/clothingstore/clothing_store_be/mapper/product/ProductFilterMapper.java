package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.constants.MoneyConstants;
import com.clothingstore.clothing_store_be.dto.product.PriceRangeResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductColorOptionResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductFiltersResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapper;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapper;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductFilter;
import com.clothingstore.clothing_store_be.model.product.ProductPriceRange;
import org.mapstruct.BeanMapping;
import org.mapstruct.Context;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.NullValueMappingStrategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        uses = {MoneyMapper.class, LocalizedTextMapper.class})
public interface ProductFilterMapper {

    @BeanMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    @Mapping(target = "searchTerm", source = "q", qualifiedByName = "toSearchTerm")
    @Mapping(target = "minPrice", source = "minPrice", qualifiedByName = "toLowerPriceBound")
    @Mapping(target = "maxPrice", source = "maxPrice", qualifiedByName = "toUpperPriceBound")
    @Mapping(target = "sizes", source = "sizes", qualifiedByName = "toSelectedValues")
    @Mapping(target = "colors", source = "colors", qualifiedByName = "toSelectedValues")
    ProductFilter toProductFilter(String q, BigDecimal minPrice, BigDecimal maxPrice, List<String> sizes,
            List<String> colors);

    ProductColorOptionResponse toProductColorOptionResponse(ProductColor productColor, @Context Locale locale,
            @Context I18nProperties i18nProperties);

    List<ProductColorOptionResponse> toProductColorOptionResponses(List<ProductColor> productColors,
            @Context Locale locale, @Context I18nProperties i18nProperties);

    PriceRangeResponse toPriceRangeResponse(ProductPriceRange productPriceRange,
            @Context StoreProperties storeProperties);

    default ProductFiltersResponse toProductFiltersResponse(List<String> sizes, List<ProductColorOptionResponse> colors,
            Optional<ProductPriceRange> priceRange, @Context StoreProperties storeProperties) {
        return new ProductFiltersResponse(
                Optional.ofNullable(sizes).orElseGet(List::of),
                Optional.ofNullable(colors).orElseGet(List::of),
                priceRange.map(range -> toPriceRangeResponse(range, storeProperties)).orElse(null));
    }

    @Named("toSearchTerm")
    default String toSearchTerm(String q) {
        return Optional.ofNullable(q)
                .map(String::strip)
                .filter(Predicate.not(String::isEmpty))
                .orElse(null);
    }

    @Named("toLowerPriceBound")
    default BigDecimal toLowerPriceBound(BigDecimal minPrice) {
        return Optional.ofNullable(minPrice)
                .map(price -> price.setScale(MoneyConstants.AMOUNT_FRACTION_DIGITS, RoundingMode.CEILING))
                .orElse(null);
    }

    @Named("toUpperPriceBound")
    default BigDecimal toUpperPriceBound(BigDecimal maxPrice) {
        return Optional.ofNullable(maxPrice)
                .map(price -> price.setScale(MoneyConstants.AMOUNT_FRACTION_DIGITS, RoundingMode.FLOOR))
                .orElse(null);
    }

    @Named("toSelectedValues")
    default List<String> toSelectedValues(List<String> selectedValues) {
        return Optional.ofNullable(selectedValues)
                .orElseGet(List::of)
                .stream()
                .distinct()
                .toList();
    }
}
