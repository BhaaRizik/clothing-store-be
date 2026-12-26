package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.model.product.ProductSort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductSortMapperTest {

    private static final Locale HEBREW = Locale.of("he");
    private static final I18nProperties I18N = new I18nProperties(List.of(HEBREW, Locale.ENGLISH, Locale.of("ar")),
            Locale.ENGLISH);

    private final ProductSortMapper productSortMapper = new ProductSortMapperImpl();

    @ParameterizedTest
    @CsvSource({"newest, NEWEST", "name, NAME", "price_asc, PRICE_ASC", "price_desc, PRICE_DESC"})
    void mapsSortParameterToSortOption(String sortParameter, ProductSort expectedSort) {
        assertThat(productSortMapper.toProductSort(sortParameter)).isEqualTo(expectedSort);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PRICE_DESC", "cheapest", ""})
    void unknownSortParameterIsRejected(String sortParameter) {
        assertThatThrownBy(() -> productSortMapper.toProductSort(sortParameter))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({"NEWEST, createdAt, DESC", "PRICE_ASC, effectivePrice, ASC", "PRICE_DESC, effectivePrice, DESC"})
    void languageNeutralSortsIgnoreTheLocaleAndBreakTiesById(ProductSort productSort, String property,
            Sort.Direction direction) {
        assertThat(productSortMapper.toLocalizedSort(productSort, HEBREW, I18N))
                .isEqualTo(Sort.by(new Sort.Order(direction, property), Sort.Order.asc("id")));
    }

    @Test
    void nameSortUsesTheRequestedLanguageThenTheFallbackLanguageThenId() {
        assertThat(productSortMapper.toLocalizedSort(ProductSort.NAME, HEBREW, I18N))
                .isEqualTo(Sort.by(Sort.Order.asc("name.he"), Sort.Order.asc("name.en"), Sort.Order.asc("id")));
    }

    @Test
    void nameSortInTheFallbackLanguageDoesNotRepeatTheProperty() {
        assertThat(productSortMapper.toLocalizedSort(ProductSort.NAME, Locale.ENGLISH, I18N))
                .isEqualTo(Sort.by(Sort.Order.asc("name.en"), Sort.Order.asc("id")));
    }
}
