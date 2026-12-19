package com.clothingstore.clothing_store_be.service.category;

import com.clothingstore.clothing_store_be.dto.category.AdminCategoryCreateRequest;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryResponse;
import com.clothingstore.clothing_store_be.dto.category.AdminCategoryUpdateRequest;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.exception.category.CategoryHasActiveProductsException;
import com.clothingstore.clothing_store_be.exception.category.CategoryNotFoundException;
import com.clothingstore.clothing_store_be.exception.category.CategorySlugExistsException;
import com.clothingstore.clothing_store_be.mapper.category.AdminCategoryMapperImpl;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.category.CategoryDetailsUpdate;
import com.clothingstore.clothing_store_be.model.category.CategoryProductCount;
import com.clothingstore.clothing_store_be.repository.category.CategoryRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminCategoryServiceTest {

    private static final String CATEGORY_ID = "650000000000000000000010";
    private static final String ADMIN_ID = "650000000000000000000001";
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");
    private static final Map<String, String> NAME = Map.of("he", "נשים", "en", "Women", "ar", "نساء");

    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final AdminCategoryService adminCategoryService = new AdminCategoryService(categoryRepository,
            productRepository, new AdminCategoryMapperImpl(new LocalizedTextMapperImpl()), Clock.fixed(NOW, ZoneOffset.UTC));

    private static Category category(String id, String slug, boolean active) {
        return new Category(id, slug, NAME, null, null, "/images/catalog/category-women.svg", 10, active, CREATED_AT,
                CREATED_AT);
    }

    @Test
    void listIncludesInactiveCategoriesWithTheirProductCountsAndZeroForEmptyOnes() {
        when(categoryRepository.findAllByOrderByDisplayOrderAscNameAsc()).thenReturn(List.of(
                category(CATEGORY_ID, "women", true), category("650000000000000000000011", "archive", false)));
        when(productRepository.countProductsByCategory()).thenReturn(List.of(
                new CategoryProductCount(CATEGORY_ID, 3, 2), new CategoryProductCount(null, 1, 0)));

        List<AdminCategoryResponse> categories = adminCategoryService.listCategories();

        assertThat(categories).extracting(AdminCategoryResponse::slug).containsExactly("women", "archive");
        assertThat(categories.getFirst().productCount()).isEqualTo(3);
        assertThat(categories.getFirst().activeProductCount()).isEqualTo(2);
        assertThat(categories.getFirst().name()).isEqualTo(NAME);
        assertThat(categories.getFirst().description()).isEmpty();
        assertThat(categories.get(1).active()).isFalse();
        assertThat(categories.get(1).productCount()).isZero();
        assertThat(categories.get(1).activeProductCount()).isZero();
    }

    @Test
    void createInsertsANewCategoryWithTimestampsAndNoParent() {
        when(categoryRepository.existsBySlug("women")).thenReturn(false);
        when(categoryRepository.insert(any(Category.class))).thenAnswer(invocation -> {
            Category toInsert = invocation.getArgument(0);
            return new Category(CATEGORY_ID, toInsert.slug(), toInsert.name(), toInsert.description(),
                    toInsert.parentId(), toInsert.imageUrl(), toInsert.displayOrder(), toInsert.active(),
                    toInsert.createdAt(), toInsert.updatedAt());
        });

        AdminCategoryResponse created = adminCategoryService.createCategory(new AdminCategoryCreateRequest("women",
                NAME, null, null, 7, false), ADMIN_ID);

        ArgumentCaptor<Category> inserted = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).insert(inserted.capture());
        assertThat(inserted.getValue()).isEqualTo(new Category(null, "women", NAME, Map.of(), null, null, 7, false,
                NOW, NOW));
        assertThat(created.id()).isEqualTo(CATEGORY_ID);
        assertThat(created.productCount()).isZero();
    }

    @Test
    void existingSlugIsRejectedBeforeInserting() {
        when(categoryRepository.existsBySlug("women")).thenReturn(true);

        assertThatThrownBy(() -> adminCategoryService.createCategory(new AdminCategoryCreateRequest("women", NAME,
                null, null, 1, true), ADMIN_ID)).isInstanceOf(CategorySlugExistsException.class);
        verify(categoryRepository, never()).insert(any(Category.class));
    }

    @Test
    void duplicateKeyRaceOnInsertIsReportedAsSlugConflict() {
        when(categoryRepository.existsBySlug("women")).thenReturn(false);
        when(categoryRepository.insert(any(Category.class))).thenThrow(new DuplicateKeyException("uk_categories_slug"));

        assertThatThrownBy(() -> adminCategoryService.createCategory(new AdminCategoryCreateRequest("women", NAME,
                null, null, 1, true), ADMIN_ID)).isInstanceOf(CategorySlugExistsException.class);
    }

    @Test
    void updateWritesOnlyTheEditableFieldsAndReturnsCounts() {
        when(categoryRepository.updateCategoryDetails(anyString(), any())).thenReturn(
                Optional.of(category(CATEGORY_ID, "women", true)));
        when(productRepository.countByCategoryId(CATEGORY_ID)).thenReturn(4L);
        when(productRepository.countByCategoryIdAndActiveTrue(CATEGORY_ID)).thenReturn(1L);

        AdminCategoryResponse updated = adminCategoryService.updateCategory(CATEGORY_ID,
                new AdminCategoryUpdateRequest(NAME, Map.of("en", "For her"), null, 3), ADMIN_ID);

        verify(categoryRepository).updateCategoryDetails(CATEGORY_ID,
                new CategoryDetailsUpdate(NAME, Map.of("en", "For her"), null, 3, NOW));
        assertThat(updated.productCount()).isEqualTo(4);
        assertThat(updated.activeProductCount()).isEqualTo(1);
    }

    @Test
    void updateOfUnknownCategoryIsNotFound() {
        when(categoryRepository.updateCategoryDetails(anyString(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminCategoryService.updateCategory(CATEGORY_ID,
                new AdminCategoryUpdateRequest(NAME, null, null, 3), ADMIN_ID))
                .isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void deactivatingACategoryWithActiveProductsIsRejectedWithoutWriting() {
        when(categoryRepository.existsById(CATEGORY_ID)).thenReturn(true);
        when(productRepository.existsByCategoryIdAndActiveTrue(CATEGORY_ID)).thenReturn(true);

        assertThatThrownBy(() -> adminCategoryService.updateCategoryStatus(CATEGORY_ID,
                new UpdateActiveStatusRequest(false), ADMIN_ID)).isInstanceOf(CategoryHasActiveProductsException.class);
        verify(categoryRepository, never()).updateCategoryActive(anyString(), anyBoolean(), any());
    }

    @Test
    void deactivatingACategoryWithOnlyInactiveProductsSucceeds() {
        when(categoryRepository.existsById(CATEGORY_ID)).thenReturn(true);
        when(productRepository.existsByCategoryIdAndActiveTrue(CATEGORY_ID)).thenReturn(false);
        when(categoryRepository.updateCategoryActive(CATEGORY_ID, false, NOW))
                .thenReturn(Optional.of(category(CATEGORY_ID, "women", false)));

        assertThat(adminCategoryService.updateCategoryStatus(CATEGORY_ID, new UpdateActiveStatusRequest(false),
                ADMIN_ID).active()).isFalse();
    }

    @Test
    void activatingNeverChecksProducts() {
        when(categoryRepository.existsById(CATEGORY_ID)).thenReturn(true);
        when(categoryRepository.updateCategoryActive(CATEGORY_ID, true, NOW))
                .thenReturn(Optional.of(category(CATEGORY_ID, "women", true)));

        assertThat(adminCategoryService.updateCategoryStatus(CATEGORY_ID, new UpdateActiveStatusRequest(true),
                ADMIN_ID).active()).isTrue();
        verify(productRepository, never()).existsByCategoryIdAndActiveTrue(anyString());
    }

    @Test
    void statusChangeOfUnknownCategoryIsNotFound() {
        when(categoryRepository.existsById(CATEGORY_ID)).thenReturn(false);

        Arrays.asList(true, false).forEach(active -> assertThatThrownBy(() -> adminCategoryService
                .updateCategoryStatus(CATEGORY_ID, new UpdateActiveStatusRequest(active), ADMIN_ID))
                .isInstanceOf(CategoryNotFoundException.class));
    }
}
