package com.clothingstore.clothing_store_be.mapper.product;

import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.product.PriceRangeResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductFiltersResponse;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.model.product.ProductFilter;
import com.clothingstore.clothing_store_be.model.product.ProductPriceRange;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ProductFilterMapperTest {

    private final ProductFilterMapper productFilterMapper =
            new ProductFilterMapperImpl(new MoneyMapperImpl(), new LocalizedTextMapperImpl());

    @Test
    void missingParametersGiveAnEmptyFilter() {
        assertThat(productFilterMapper.toProductFilter(null, null, null, null, null))
                .isEqualTo(new ProductFilter(null, null, null, List.of(), List.of()));
    }

    @Test
    void trimsTheSearchTermAndTreatsBlankAsNoSearch() {
        assertThat(productFilterMapper.toSearchTerm("  Oxford  ")).isEqualTo("Oxford");
        assertThat(productFilterMapper.toSearchTerm(" \t ")).isNull();
        assertThat(productFilterMapper.toSearchTerm(null)).isNull();
    }

    @Test
    void roundsPriceBoundsInwardToCentsAndDeduplicatesSelections() {
        ProductFilter filter = productFilterMapper.toProductFilter(" tee ", new BigDecimal("10.001"),
                new BigDecimal("20.999"), List.of("M", "M", "L"), List.of("navy", "navy"));

        assertThat(filter).isEqualTo(new ProductFilter("tee", new BigDecimal("10.01"), new BigDecimal("20.99"),
                List.of("M", "L"), List.of("navy")));
    }

    @Test
    void wholePriceBoundsKeepTheirValue() {
        ProductFilter filter = productFilterMapper.toProductFilter(null, new BigDecimal("50"), new BigDecimal("0"),
                null, null);

        assertThat(filter.minPrice()).isEqualTo(new BigDecimal("50.00"));
        assertThat(filter.maxPrice()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void mapsFilterOptionsWithFormattedPriceRangeOrNull() {
        StoreProperties storeProperties = new StoreProperties("ILS");

        assertThat(productFilterMapper.toProductFiltersResponse(List.of("M"), List.of(),
                Optional.of(new ProductPriceRange(new BigDecimal("9.9"), new BigDecimal("100"))), storeProperties))
                .isEqualTo(new ProductFiltersResponse(List.of("M"), List.of(),
                        new PriceRangeResponse(new Money("9.90", "ILS"), new Money("100.00", "ILS"))));
        assertThat(productFilterMapper.toProductFiltersResponse(null, null, Optional.empty(), storeProperties))
                .isEqualTo(new ProductFiltersResponse(List.of(), List.of(), null));
    }
}
