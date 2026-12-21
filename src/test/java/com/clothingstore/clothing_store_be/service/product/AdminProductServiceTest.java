package com.clothingstore.clothing_store_be.service.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductDetailsResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductImageRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductSummaryResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductUpdateRequest;
import com.clothingstore.clothing_store_be.exception.category.CategoryNotFoundException;
import com.clothingstore.clothing_store_be.exception.product.ProductNotActivatableException;
import com.clothingstore.clothing_store_be.exception.product.ProductNotFoundException;
import com.clothingstore.clothing_store_be.exception.product.ProductSlugExistsException;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.MoneyMapperImpl;
import com.clothingstore.clothing_store_be.mapper.product.AdminProductMapperImpl;
import com.clothingstore.clothing_store_be.mapper.product.AdminProductVariantMapperImpl;
import com.clothingstore.clothing_store_be.mapper.product.ProductFilterMapperImpl;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.product.AdminProductFilter;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductDetailsUpdate;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.model.product.ProductVariantStats;
import com.clothingstore.clothing_store_be.repository.category.CategoryRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminProductServiceTest {

    private static final String PRODUCT_ID = "650000000000000000000100";
    private static final String CATEGORY_ID = "650000000000000000000010";
    private static final String OTHER_CATEGORY_ID = "650000000000000000000011";
    private static final String ADMIN_ID = "650000000000000000000001";
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");
    private static final Map<String, String> NAME = Map.of("he", "חולצה", "en", "Shirt", "ar", "قميص");
    private static final I18nProperties I18N = new I18nProperties(
            List.of(Locale.of("he"), Locale.ENGLISH, Locale.of("ar")), Locale.ENGLISH);
    private static final StoreProperties STORE = new StoreProperties("ILS");
    private static final AdminProductImageRequest IMAGE_REQUEST =
            new AdminProductImageRequest("/images/catalog/shirt.svg", null, "blue");

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductVariantRepository productVariantRepository = mock(ProductVariantRepository.class);
    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private AdminProductService adminProductService;

    @BeforeEach
    void createService() {
        LocalizedTextMapperImpl localizedTextMapper = new LocalizedTextMapperImpl();
        MoneyMapperImpl moneyMapper = new MoneyMapperImpl();
        adminProductService = new AdminProductService(productRepository, productVariantRepository, categoryRepository,
                new AdminProductMapperImpl(moneyMapper, localizedTextMapper,
                        new ProductFilterMapperImpl(moneyMapper, localizedTextMapper),
                        new AdminProductVariantMapperImpl(localizedTextMapper)),
                STORE, I18N, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Product product(boolean active, String categoryId) {
        return new Product(PRODUCT_ID, "shirt", NAME, Map.of("en", "Cotton"), categoryId, "Acme", List.of(),
                new BigDecimal("129.9"), null, active, false, CREATED_AT, CREATED_AT);
    }

    private static Category category(String id, boolean active) {
        return new Category(id, "men", Map.of("he", "גברים", "en", "Men", "ar", "رجال"), Map.of(), null, null, 1,
                active, CREATED_AT, CREATED_AT);
    }

    private static ProductVariant variant(String id, boolean active, int stockQuantity) {
        return new ProductVariant(id, PRODUCT_ID, "SKU-" + id, "M",
                new ProductColor("blue", Map.of("en", "Blue"), "#1E3A8A"), stockQuantity, active, 1, CREATED_AT,
                CREATED_AT);
    }

    private static AdminProductCreateRequest createRequest() {
        return new AdminProductCreateRequest("shirt", NAME, null, CATEGORY_ID, null, List.of(), new BigDecimal("129.90"),
                new BigDecimal("99.90"), true);
    }

    private static AdminProductUpdateRequest updateRequest(String categoryId) {
        return new AdminProductUpdateRequest(NAME, Map.of("en", "Linen"), categoryId, "Acme", List.of(IMAGE_REQUEST),
                new BigDecimal("150.00"), null, false);
    }

    @Test
    void listFiltersSortsByUpdatedAtAndAddsCategoryNamesAndVariantStats() {
        Product withoutVariants = new Product("650000000000000000000101", "belt", NAME, Map.of(), OTHER_CATEGORY_ID,
                null, List.of(), new BigDecimal("50"), new BigDecimal("40"), false, false, CREATED_AT, CREATED_AT);
        when(productRepository.findProductsByAdminFilter(any(), any())).thenAnswer(invocation ->
                new PageImpl<>(List.of(product(true, CATEGORY_ID), withoutVariants), invocation.getArgument(1), 7));
        when(categoryRepository.findAllById(List.of(CATEGORY_ID, OTHER_CATEGORY_ID)))
                .thenReturn(List.of(category(CATEGORY_ID, true)));
        when(productVariantRepository.findVariantStats(List.of(PRODUCT_ID, "650000000000000000000101")))
                .thenReturn(List.of(new ProductVariantStats(PRODUCT_ID, 3, 12)));

        PageResponse<AdminProductSummaryResponse> page = adminProductService.listProducts("  shirt ", CATEGORY_ID,
                true, 1, 2, Locale.of("he"));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(productRepository).findProductsByAdminFilter(eq(new AdminProductFilter("shirt", CATEGORY_ID, true)),
                pageable.capture());
        assertThat(pageable.getValue()).isEqualTo(PageRequest.of(1, 2,
                Sort.by(Sort.Direction.DESC, "updatedAt", "id")));
        assertThat(page.totalItems()).isEqualTo(7);
        assertThat(page.items()).hasSize(2);
        AdminProductSummaryResponse first = page.items().getFirst();
        assertThat(first.name()).isEqualTo("חולצה");
        assertThat(first.categoryName()).isEqualTo("גברים");
        assertThat(first.basePrice()).isEqualTo(new Money("129.90", "ILS"));
        assertThat(first.salePrice()).isNull();
        assertThat(first.variantCount()).isEqualTo(3);
        assertThat(first.totalStock()).isEqualTo(12);
        AdminProductSummaryResponse second = page.items().get(1);
        assertThat(second.categoryName()).isNull();
        assertThat(second.salePrice()).isEqualTo(new Money("40.00", "ILS"));
        assertThat(second.variantCount()).isZero();
        assertThat(second.totalStock()).isZero();
    }

    @Test
    void blankSearchTermAndMissingFiltersMeanNoFilter() {
        when(productRepository.findProductsByAdminFilter(any(), any())).thenAnswer(invocation ->
                new PageImpl<>(List.of(), invocation.getArgument(1), 0));

        adminProductService.listProducts("   ", null, null, 0, 20, Locale.ENGLISH);

        verify(productRepository).findProductsByAdminFilter(eq(new AdminProductFilter(null, null, null)), any());
    }

    @Test
    void detailsIncludeEveryLanguageAndAllVariantsWithStock() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product(true, CATEGORY_ID)));
        when(productVariantRepository.findByProductIdOrderByDisplayOrderAscIdAsc(PRODUCT_ID))
                .thenReturn(List.of(variant("v1", true, 4), variant("v2", false, 0)));

        AdminProductDetailsResponse details = adminProductService.getProduct(PRODUCT_ID);

        assertThat(details.name()).isEqualTo(NAME);
        assertThat(details.basePrice()).isEqualTo(new Money("129.90", "ILS"));
        assertThat(details.variants()).hasSize(2);
        assertThat(details.variants().get(1).active()).isFalse();
        assertThat(details.variants().get(1).stockQuantity()).isZero();
        assertThat(details.variants().getFirst().color().name()).containsEntry("en", "Blue");
    }

    @Test
    void unknownProductIsNotFound() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminProductService.getProduct(PRODUCT_ID))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void createInsertsAnInactiveProductWithTimestamps() {
        when(categoryRepository.existsById(CATEGORY_ID)).thenReturn(true);
        when(productRepository.existsBySlug("shirt")).thenReturn(false);
        when(productRepository.insert(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AdminProductDetailsResponse created = adminProductService.createProduct(createRequest(), ADMIN_ID);

        ArgumentCaptor<Product> inserted = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).insert(inserted.capture());
        assertThat(inserted.getValue()).isEqualTo(new Product(null, "shirt", NAME, Map.of(), CATEGORY_ID, null, List.of(),
                new BigDecimal("129.90"), new BigDecimal("99.90"), false, true, NOW, NOW));
        assertThat(created.active()).isFalse();
        assertThat(created.featured()).isTrue();
        assertThat(created.variants()).isEmpty();
    }

    @Test
    void createWithUnknownCategoryIsCategoryNotFound() {
        when(categoryRepository.existsById(CATEGORY_ID)).thenReturn(false);

        assertThatThrownBy(() -> adminProductService.createProduct(createRequest(), ADMIN_ID))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(productRepository, never()).insert(any(Product.class));
    }

    @Test
    void existingSlugAndDuplicateKeyRaceAreSlugConflicts() {
        when(categoryRepository.existsById(CATEGORY_ID)).thenReturn(true);
        when(productRepository.existsBySlug("shirt")).thenReturn(true);
        assertThatThrownBy(() -> adminProductService.createProduct(createRequest(), ADMIN_ID))
                .isInstanceOf(ProductSlugExistsException.class);

        when(productRepository.existsBySlug("shirt")).thenReturn(false);
        when(productRepository.insert(any(Product.class))).thenThrow(new DuplicateKeyException("uk_products_slug"));
        assertThatThrownBy(() -> adminProductService.createProduct(createRequest(), ADMIN_ID))
                .isInstanceOf(ProductSlugExistsException.class);
    }

    @Test
    void updateWritesTheEditableFieldsOnly() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product(true, CATEGORY_ID)));
        when(categoryRepository.findById(OTHER_CATEGORY_ID)).thenReturn(Optional.of(category(OTHER_CATEGORY_ID, true)));
        when(productRepository.updateProductDetails(anyString(), any()))
                .thenReturn(Optional.of(product(true, OTHER_CATEGORY_ID)));

        adminProductService.updateProduct(PRODUCT_ID, updateRequest(OTHER_CATEGORY_ID), ADMIN_ID);

        verify(productRepository).updateProductDetails(PRODUCT_ID, new ProductDetailsUpdate(NAME,
                Map.of("en", "Linen"), OTHER_CATEGORY_ID, "Acme", List.of(new ProductImage("/images/catalog/shirt.svg",
                Map.of(), "blue")), new BigDecimal("150.00"), null, false, NOW));
    }

    @Test
    void updateToUnknownCategoryIsCategoryNotFound() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product(false, CATEGORY_ID)));
        when(categoryRepository.findById(OTHER_CATEGORY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminProductService.updateProduct(PRODUCT_ID, updateRequest(OTHER_CATEGORY_ID),
                ADMIN_ID)).isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void activeProductCannotMoveToAnInactiveCategoryButAnInactiveOneCan() {
        when(categoryRepository.findById(OTHER_CATEGORY_ID))
                .thenReturn(Optional.of(category(OTHER_CATEGORY_ID, false)));
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product(true, CATEGORY_ID)));

        assertThatThrownBy(() -> adminProductService.updateProduct(PRODUCT_ID, updateRequest(OTHER_CATEGORY_ID),
                ADMIN_ID)).isInstanceOf(ProductNotActivatableException.class);
        verify(productRepository, never()).updateProductDetails(anyString(), any());

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product(false, CATEGORY_ID)));
        when(productRepository.updateProductDetails(anyString(), any()))
                .thenReturn(Optional.of(product(false, OTHER_CATEGORY_ID)));
        assertThat(adminProductService.updateProduct(PRODUCT_ID, updateRequest(OTHER_CATEGORY_ID), ADMIN_ID)
                .categoryId()).isEqualTo(OTHER_CATEGORY_ID);
    }

    @Test
    void activationNeedsAnActiveCategoryAndAnActiveVariant() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product(false, CATEGORY_ID)));
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category(CATEGORY_ID, true)));
        when(productVariantRepository.existsByProductIdAndActiveTrue(PRODUCT_ID)).thenReturn(false);
        assertThatThrownBy(() -> adminProductService.updateProductStatus(PRODUCT_ID,
                new UpdateActiveStatusRequest(true), ADMIN_ID)).isInstanceOf(ProductNotActivatableException.class);

        when(productVariantRepository.existsByProductIdAndActiveTrue(PRODUCT_ID)).thenReturn(true);
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category(CATEGORY_ID, false)));
        assertThatThrownBy(() -> adminProductService.updateProductStatus(PRODUCT_ID,
                new UpdateActiveStatusRequest(true), ADMIN_ID)).isInstanceOf(ProductNotActivatableException.class);

        verify(productRepository, never()).updateProductActive(anyString(), anyBoolean(), any());
    }

    @Test
    void activationSucceedsWithAnActiveCategoryAndAnActiveVariant() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product(false, CATEGORY_ID)));
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category(CATEGORY_ID, true)));
        when(productVariantRepository.existsByProductIdAndActiveTrue(PRODUCT_ID)).thenReturn(true);
        when(productRepository.updateProductActive(PRODUCT_ID, true, NOW))
                .thenReturn(Optional.of(product(true, CATEGORY_ID)));

        assertThat(adminProductService.updateProductStatus(PRODUCT_ID, new UpdateActiveStatusRequest(true),
                ADMIN_ID).active()).isTrue();
    }

    @Test
    void deactivationIsAlwaysAllowed() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product(true, CATEGORY_ID)));
        when(productRepository.updateProductActive(PRODUCT_ID, false, NOW))
                .thenReturn(Optional.of(product(false, CATEGORY_ID)));

        assertThat(adminProductService.updateProductStatus(PRODUCT_ID, new UpdateActiveStatusRequest(false),
                ADMIN_ID).active()).isFalse();
        verify(productVariantRepository, never()).existsByProductIdAndActiveTrue(anyString());
    }
}
