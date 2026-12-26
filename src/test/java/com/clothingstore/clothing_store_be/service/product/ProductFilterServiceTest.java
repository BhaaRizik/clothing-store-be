package com.clothingstore.clothing_store_be.service.product;

import com.clothingstore.clothing_store_be.config.CatalogFilterProperties;
import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.product.PriceRangeResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductColorOptionResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductFiltersResponse;
import com.clothingstore.clothing_store_be.exception.category.CategoryNotFoundException;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.mapper.product.ProductFilterMapperImpl;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductPriceRange;
import com.clothingstore.clothing_store_be.repository.product.ProductRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
import com.clothingstore.clothing_store_be.service.category.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductFilterServiceTest {

    private static final Locale HEBREW = Locale.of("he");
    private static final I18nProperties I18N = new I18nProperties(List.of(HEBREW, Locale.ENGLISH, Locale.of("ar")),
            Locale.ENGLISH);
    private static final List<String> PRODUCT_IDS = List.of("p1", "p2");

    @Mock
    private ProductRepository productRepository;
    @Mock
    private ProductVariantRepository productVariantRepository;
    @Mock
    private CategoryService categoryService;

    private ProductFilterService productFilterService;

    @BeforeEach
    void createService() {
        productFilterService = new ProductFilterService(productRepository, productVariantRepository, categoryService,
                new ProductFilterMapperImpl(new MoneyMapperImpl(), new LocalizedTextMapperImpl()),
                new CatalogFilterProperties(20, List.of("XS", "S", "M", "L", "XL", "XXL")),
                new StoreProperties("ILS"), I18N);
    }

    @Test
    void ordersSizesByConfiguredOrderThenNumericallyThenAlphabetically() {
        when(productRepository.findActiveProductIds(Optional.empty(), Optional.empty())).thenReturn(PRODUCT_IDS);
        when(productVariantRepository.findAvailableSizes(PRODUCT_IDS))
                .thenReturn(List.of("one-size", "XL", "44", "S", "9", "40", "M", "Big", "XS", "42.5"));
        when(productVariantRepository.findAvailableColors(PRODUCT_IDS)).thenReturn(List.of());
        when(productRepository.findEffectivePriceRange(Optional.empty(), Optional.empty())).thenReturn(Optional.empty());

        ProductFiltersResponse response = productFilterService.getProductFilters(null, null, Locale.ENGLISH);

        assertThat(response.sizes())
                .containsExactly("XS", "S", "M", "XL", "9", "40", "42.5", "44", "Big", "one-size");
    }

    @Test
    void localizesAndOrdersColorsByNameAndFormatsThePriceRange() {
        when(productRepository.findActiveProductIds(Optional.empty(), Optional.empty())).thenReturn(PRODUCT_IDS);
        when(productVariantRepository.findAvailableSizes(PRODUCT_IDS)).thenReturn(List.of());
        when(productVariantRepository.findAvailableColors(PRODUCT_IDS)).thenReturn(List.of(
                new ProductColor("white", Map.of("en", "White", "he", "לבן"), "#FFFFFF"),
                new ProductColor("navy", Map.of("en", "Navy"), "#1F2A44"),
                new ProductColor("black", Map.of("en", "Black", "he", "שחור"), "#000000")));
        when(productRepository.findEffectivePriceRange(Optional.empty(), Optional.empty()))
                .thenReturn(Optional.of(new ProductPriceRange(new BigDecimal("14.9"), new BigDecimal("129.00"))));

        ProductFiltersResponse response = productFilterService.getProductFilters(null, null, Locale.ENGLISH);

        assertThat(response.colors()).containsExactly(
                new ProductColorOptionResponse("black", "Black", "#000000"),
                new ProductColorOptionResponse("navy", "Navy", "#1F2A44"),
                new ProductColorOptionResponse("white", "White", "#FFFFFF"));
        assertThat(response.priceRange())
                .isEqualTo(new PriceRangeResponse(new Money("14.90", "ILS"), new Money("129.00", "ILS")));
    }

    @Test
    void colorNamesFallBackToEnglishInTheRequestedLanguage() {
        when(productRepository.findActiveProductIds(Optional.empty(), Optional.empty())).thenReturn(PRODUCT_IDS);
        when(productVariantRepository.findAvailableSizes(PRODUCT_IDS)).thenReturn(List.of());
        when(productVariantRepository.findAvailableColors(PRODUCT_IDS)).thenReturn(List.of(
                new ProductColor("navy", Map.of("en", "Navy"), "#1F2A44"),
                new ProductColor("black", Map.of("en", "Black", "he", "שחור"), null)));
        when(productRepository.findEffectivePriceRange(Optional.empty(), Optional.empty())).thenReturn(Optional.empty());

        ProductFiltersResponse response = productFilterService.getProductFilters(null, null, HEBREW);

        assertThat(response.colors()).extracting(ProductColorOptionResponse::name)
                .containsExactlyInAnyOrder("Navy", "שחור");
    }

    @Test
    void passesCategoryAndTrimmedSearchTermToRepositories() {
        Category men = new Category("cat-men", "men", Map.of("en", "Men"), null, null, null, 1, true, Instant.EPOCH,
                Instant.EPOCH);
        when(categoryService.requireActiveCategory("men")).thenReturn(men);
        when(productRepository.findActiveProductIds(Optional.of("cat-men"), Optional.of("shirt")))
                .thenReturn(PRODUCT_IDS);
        when(productVariantRepository.findAvailableSizes(PRODUCT_IDS)).thenReturn(List.of("M"));
        when(productVariantRepository.findAvailableColors(PRODUCT_IDS)).thenReturn(List.of());
        when(productRepository.findEffectivePriceRange(Optional.of("cat-men"), Optional.of("shirt")))
                .thenReturn(Optional.empty());

        ProductFiltersResponse response = productFilterService.getProductFilters("men", "  shirt ", Locale.ENGLISH);

        assertThat(response.sizes()).containsExactly("M");
        verify(productRepository).findEffectivePriceRange(Optional.of("cat-men"), Optional.of("shirt"));
    }

    @Test
    void noMatchingProductsGiveEmptyOptionsAndNullPriceRange() {
        when(productRepository.findActiveProductIds(Optional.empty(), Optional.of("zzz"))).thenReturn(List.of());

        ProductFiltersResponse response = productFilterService.getProductFilters(null, "zzz", Locale.ENGLISH);

        assertThat(response).isEqualTo(new ProductFiltersResponse(List.of(), List.of(), null));
        verifyNoInteractions(productVariantRepository);
    }

    @Test
    void unknownCategoryIsNotFound() {
        when(categoryService.requireActiveCategory("nope")).thenThrow(new CategoryNotFoundException());

        assertThatThrownBy(() -> productFilterService.getProductFilters("nope", null, Locale.ENGLISH))
                .isInstanceOf(CategoryNotFoundException.class);
        verifyNoInteractions(productRepository);
    }
}
