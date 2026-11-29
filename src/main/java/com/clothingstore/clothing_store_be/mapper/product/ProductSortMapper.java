package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.constants.LocalizationConstants;
import com.clothingstore.clothing_store_be.constants.ProductSortConstants;
import com.clothingstore.clothing_store_be.constants.ProductSortParameters;
import com.clothingstore.clothing_store_be.model.product.ProductSort;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ValueMapping;
import org.springframework.data.domain.Sort;

import java.util.Locale;
import java.util.stream.Stream;

@Mapper(componentModel = "spring")
public interface ProductSortMapper {

    @ValueMapping(source = ProductSortParameters.NEWEST, target = "NEWEST")
    @ValueMapping(source = ProductSortParameters.NAME, target = "NAME")
    @ValueMapping(source = ProductSortParameters.PRICE_ASC, target = "PRICE_ASC")
    @ValueMapping(source = ProductSortParameters.PRICE_DESC, target = "PRICE_DESC")
    @ValueMapping(source = MappingConstants.ANY_UNMAPPED, target = MappingConstants.THROW_EXCEPTION)
    ProductSort toProductSort(String sortParameter);

    default Sort toLocalizedSort(ProductSort productSort, Locale locale, I18nProperties i18nProperties) {
        Stream<String> sortProperties = productSort.isLocalized()
                ? Stream.of(locale, i18nProperties.fallbackLanguage())
                        .map(Locale::getLanguage)
                        .distinct()
                        .map(language -> LocalizationConstants.LOCALIZED_PROPERTY_FORMAT
                                .formatted(productSort.getProperty(), language))
                : Stream.of(productSort.getProperty());
        Stream<Sort.Order> sortOrders = sortProperties
                .map(sortProperty -> new Sort.Order(productSort.getDirection(), sortProperty));
        return Sort.by(Stream.concat(sortOrders, Stream.of(Sort.Order.asc(ProductSortConstants.TIE_BREAKER_PROPERTY)))
                .toList());
    }
}
