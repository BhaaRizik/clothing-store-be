package com.clothingstore.clothing_store_be.service.product;

import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductColorRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantUpdateRequest;
import com.clothingstore.clothing_store_be.dto.product.UpdateVariantStockRequest;
import com.clothingstore.clothing_store_be.exception.product.ProductNotFoundException;
import com.clothingstore.clothing_store_be.exception.product.SkuExistsException;
import com.clothingstore.clothing_store_be.exception.product.StockConflictException;
import com.clothingstore.clothing_store_be.exception.product.VariantAlreadyExistsException;
import com.clothingstore.clothing_store_be.exception.product.VariantNotFoundException;
import com.clothingstore.clothing_store_be.mapper.common.LocalizedTextMapperImpl;
import com.clothingstore.clothing_store_be.mapper.product.AdminProductVariantMapperImpl;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.model.product.ProductVariantDetailsUpdate;
import com.clothingstore.clothing_store_be.repository.product.ProductRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminProductVariantServiceTest {

    private static final String PRODUCT_ID = "650000000000000000000100";
    private static final String VARIANT_ID = "650000000000000000000200";
    private static final String ADMIN_ID = "650000000000000000000001";
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");
    private static final Map<String, String> BLUE = Map.of("he", "כחול", "en", "Blue", "ar", "أزرق");
    private static final AdminProductColorRequest BLUE_REQUEST = new AdminProductColorRequest("blue", BLUE, null);
    private static final ProductColor BLUE_COLOR = new ProductColor("blue", BLUE, null);

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductVariantRepository productVariantRepository = mock(ProductVariantRepository.class);
    private final AdminProductVariantService adminProductVariantService = new AdminProductVariantService(
            productRepository, productVariantRepository,
            new AdminProductVariantMapperImpl(new LocalizedTextMapperImpl()), Clock.fixed(NOW, ZoneOffset.UTC));

    private static ProductVariant variant(String size, int stockQuantity, boolean active) {
        return new ProductVariant(VARIANT_ID, PRODUCT_ID, "SHIRT-BLU-M", size, BLUE_COLOR, stockQuantity, active, 1,
                CREATED_AT, NOW);
    }

    private static AdminProductVariantCreateRequest createRequest(String size) {
        return new AdminProductVariantCreateRequest("SHIRT-BLU-M", size, BLUE_REQUEST, 10, 1, true);
    }

    private static AdminProductVariantUpdateRequest updateRequest() {
        return new AdminProductVariantUpdateRequest("SHIRT-BLU-L", "L", BLUE_REQUEST, 2);
    }

    @Test
    void createInsertsTheVariantForTheProductWithItsInitialStock() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.insert(any(ProductVariant.class))).thenAnswer(invocation -> {
            ProductVariant toInsert = invocation.getArgument(0);
            return new ProductVariant(VARIANT_ID, toInsert.productId(), toInsert.sku(), toInsert.size(),
                    toInsert.color(), toInsert.stockQuantity(), toInsert.active(), toInsert.displayOrder(),
                    toInsert.createdAt(), toInsert.updatedAt());
        });

        AdminProductVariantResponse created = adminProductVariantService.createVariant(PRODUCT_ID,
                createRequest("M"), ADMIN_ID);

        ArgumentCaptor<ProductVariant> inserted = ArgumentCaptor.forClass(ProductVariant.class);
        verify(productVariantRepository).insert(inserted.capture());
        assertThat(inserted.getValue()).isEqualTo(new ProductVariant(null, PRODUCT_ID, "SHIRT-BLU-M", "M", BLUE_COLOR,
                10, true, 1, NOW, NOW));
        verify(productVariantRepository).existsVariantWithOptions(PRODUCT_ID, Optional.of("M"), "blue",
                Optional.empty());
        assertThat(created.id()).isEqualTo(VARIANT_ID);
        assertThat(created.stockQuantity()).isEqualTo(10);
    }

    @Test
    void createForUnknownProductIsProductNotFound() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(false);

        assertThatThrownBy(() -> adminProductVariantService.createVariant(PRODUCT_ID, createRequest("M"), ADMIN_ID))
                .isInstanceOf(ProductNotFoundException.class);
        verifyNoInteractions(productVariantRepository);
    }

    @Test
    void sameSizeAndColorOnTheSameProductIsRejectedIncludingOneSize() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.existsVariantWithOptions(PRODUCT_ID, Optional.empty(), "blue", Optional.empty()))
                .thenReturn(true);

        assertThatThrownBy(() -> adminProductVariantService.createVariant(PRODUCT_ID, createRequest(null), ADMIN_ID))
                .isInstanceOf(VariantAlreadyExistsException.class);
        verify(productVariantRepository, never()).insert(any(ProductVariant.class));
    }

    @Test
    void existingSkuAndDuplicateKeyRaceAreSkuConflicts() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.existsBySku("SHIRT-BLU-M")).thenReturn(true);
        assertThatThrownBy(() -> adminProductVariantService.createVariant(PRODUCT_ID, createRequest("M"), ADMIN_ID))
                .isInstanceOf(SkuExistsException.class);

        when(productVariantRepository.existsBySku("SHIRT-BLU-M")).thenReturn(false);
        when(productVariantRepository.insert(any(ProductVariant.class)))
                .thenThrow(new DuplicateKeyException("uk_product_variants_sku"));
        assertThatThrownBy(() -> adminProductVariantService.createVariant(PRODUCT_ID, createRequest("M"), ADMIN_ID))
                .isInstanceOf(SkuExistsException.class);
    }

    @Test
    void duplicateKeyOnTheOptionsIndexIsAVariantConflictOnCreateAndUpdate() {
        DuplicateKeyException duplicateOptions = new DuplicateKeyException(
                "E11000 duplicate key error collection: store.product_variants index: "
                        + "uk_product_variants_product_size_color dup key: { productId: ObjectId('x'), size: \"M\" }");
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.insert(any(ProductVariant.class))).thenThrow(duplicateOptions);
        assertThatThrownBy(() -> adminProductVariantService.createVariant(PRODUCT_ID, createRequest("M"), ADMIN_ID))
                .isInstanceOf(VariantAlreadyExistsException.class);

        when(productVariantRepository.findByIdAndProductId(VARIANT_ID, PRODUCT_ID))
                .thenReturn(Optional.of(variant("M", 7, true)));
        when(productVariantRepository.updateVariantDetails(anyString(), anyString(), any())).thenThrow(duplicateOptions);
        assertThatThrownBy(() -> adminProductVariantService.updateVariant(PRODUCT_ID, VARIANT_ID, updateRequest(),
                ADMIN_ID)).isInstanceOf(VariantAlreadyExistsException.class);
    }

    @Test
    void duplicateKeyOnTheSkuIndexIsASkuConflictAndOnAnyOtherIndexIsRethrown() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.insert(any(ProductVariant.class))).thenThrow(new DuplicateKeyException(
                "E11000 duplicate key error collection: store.product_variants index: uk_product_variants_sku "
                        + "dup key: { sku: \"SHIRT-BLU-M\" }"));
        assertThatThrownBy(() -> adminProductVariantService.createVariant(PRODUCT_ID, createRequest("M"), ADMIN_ID))
                .isInstanceOf(SkuExistsException.class);

        DuplicateKeyException duplicateId = new DuplicateKeyException(
                "E11000 duplicate key error collection: store.product_variants index: _id_ dup key: { _id: 1 }");
        when(productVariantRepository.insert(any(ProductVariant.class))).thenThrow(duplicateId);
        assertThatThrownBy(() -> adminProductVariantService.createVariant(PRODUCT_ID, createRequest("M"), ADMIN_ID))
                .isSameAs(duplicateId);
    }

    @Test
    void updateChecksOptionsAndSkuAgainstOtherVariantsAndNeverTouchesStock() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.findByIdAndProductId(VARIANT_ID, PRODUCT_ID))
                .thenReturn(Optional.of(variant("M", 7, true)));
        when(productVariantRepository.updateVariantDetails(anyString(), anyString(), any()))
                .thenReturn(Optional.of(variant("L", 7, true)));

        AdminProductVariantResponse updated = adminProductVariantService.updateVariant(PRODUCT_ID, VARIANT_ID,
                updateRequest(), ADMIN_ID);

        verify(productVariantRepository).existsVariantWithOptions(PRODUCT_ID, Optional.of("L"), "blue",
                Optional.of(VARIANT_ID));
        verify(productVariantRepository).existsBySkuAndIdNot("SHIRT-BLU-L", VARIANT_ID);
        verify(productVariantRepository).updateVariantDetails(PRODUCT_ID, VARIANT_ID,
                new ProductVariantDetailsUpdate("SHIRT-BLU-L", "L", BLUE_COLOR, 2, NOW));
        assertThat(updated.stockQuantity()).isEqualTo(7);
    }

    @Test
    void updateOfAVariantOfAnotherProductIsVariantNotFound() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.findByIdAndProductId(VARIANT_ID, PRODUCT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminProductVariantService.updateVariant(PRODUCT_ID, VARIANT_ID, updateRequest(),
                ADMIN_ID)).isInstanceOf(VariantNotFoundException.class);
        verify(productVariantRepository, never()).updateVariantDetails(anyString(), anyString(), any());
    }

    @Test
    void updateToOptionsOrSkuOfAnotherVariantIsAConflict() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.findByIdAndProductId(VARIANT_ID, PRODUCT_ID))
                .thenReturn(Optional.of(variant("M", 7, true)));
        when(productVariantRepository.existsVariantWithOptions(PRODUCT_ID, Optional.of("L"), "blue",
                Optional.of(VARIANT_ID))).thenReturn(true);
        assertThatThrownBy(() -> adminProductVariantService.updateVariant(PRODUCT_ID, VARIANT_ID, updateRequest(),
                ADMIN_ID)).isInstanceOf(VariantAlreadyExistsException.class);

        when(productVariantRepository.existsVariantWithOptions(PRODUCT_ID, Optional.of("L"), "blue",
                Optional.of(VARIANT_ID))).thenReturn(false);
        when(productVariantRepository.existsBySkuAndIdNot("SHIRT-BLU-L", VARIANT_ID)).thenReturn(true);
        assertThatThrownBy(() -> adminProductVariantService.updateVariant(PRODUCT_ID, VARIANT_ID, updateRequest(),
                ADMIN_ID)).isInstanceOf(SkuExistsException.class);

        when(productVariantRepository.existsBySkuAndIdNot("SHIRT-BLU-L", VARIANT_ID)).thenReturn(false);
        when(productVariantRepository.updateVariantDetails(anyString(), anyString(), any()))
                .thenThrow(new DuplicateKeyException("uk_product_variants_sku"));
        assertThatThrownBy(() -> adminProductVariantService.updateVariant(PRODUCT_ID, VARIANT_ID, updateRequest(),
                ADMIN_ID)).isInstanceOf(SkuExistsException.class);
    }

    @Test
    void deactivatingTheLastActiveVariantOfAnActiveProductIsAllowedAndLeavesTheProductUntouched() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.updateVariantActive(PRODUCT_ID, VARIANT_ID, false, NOW))
                .thenReturn(Optional.of(variant("M", 5, false)));

        AdminProductVariantResponse deactivated = adminProductVariantService.updateVariantStatus(PRODUCT_ID,
                VARIANT_ID, new UpdateActiveStatusRequest(false), ADMIN_ID);

        assertThat(deactivated.active()).isFalse();
        assertThat(deactivated.stockQuantity()).isEqualTo(5);
        verify(productRepository, never()).updateProductActive(anyString(), anyBoolean(), any());
        verify(productVariantRepository, never()).existsByProductIdAndActiveTrue(anyString());
    }

    @Test
    void stockIsSetWithAConditionalUpdateOnTheExpectedValue() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.setStockIfUnchanged(PRODUCT_ID, VARIANT_ID, 10, 25, NOW))
                .thenReturn(Optional.of(variant("M", 25, true)));

        AdminProductVariantResponse updated = adminProductVariantService.updateVariantStock(PRODUCT_ID, VARIANT_ID,
                new UpdateVariantStockRequest(25, 10), ADMIN_ID);

        assertThat(updated.stockQuantity()).isEqualTo(25);
        verify(productVariantRepository, never()).findByIdAndProductId(anyString(), anyString());
    }

    @Test
    void settingTheStockOfAnActiveProductsVariantToZeroIsAllowedAndLeavesTheProductActive() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.setStockIfUnchanged(PRODUCT_ID, VARIANT_ID, 3, 0, NOW))
                .thenReturn(Optional.of(variant("M", 0, true)));

        AdminProductVariantResponse updated = adminProductVariantService.updateVariantStock(PRODUCT_ID, VARIANT_ID,
                new UpdateVariantStockRequest(0, 3), ADMIN_ID);

        assertThat(updated.stockQuantity()).isZero();
        assertThat(updated.active()).isTrue();
        verify(productRepository, never()).updateProductActive(anyString(), anyBoolean(), any());
    }

    @Test
    void stockChangedMeanwhileIsAConflictCarryingTheCurrentStock() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.setStockIfUnchanged(PRODUCT_ID, VARIANT_ID, 10, 25, NOW))
                .thenReturn(Optional.empty());
        when(productVariantRepository.findByIdAndProductId(VARIANT_ID, PRODUCT_ID))
                .thenReturn(Optional.of(variant("M", 8, true)));

        assertThatThrownBy(() -> adminProductVariantService.updateVariantStock(PRODUCT_ID, VARIANT_ID,
                new UpdateVariantStockRequest(25, 10), ADMIN_ID))
                .isInstanceOf(StockConflictException.class)
                .satisfies(exception -> assertThat(((StockConflictException) exception).getProblemProperties())
                        .containsEntry("currentStockQuantity", 8));
    }

    @Test
    void stockUpdateOfUnknownProductOrForeignVariantIsNotFound() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(false);
        assertThatThrownBy(() -> adminProductVariantService.updateVariantStock(PRODUCT_ID, VARIANT_ID,
                new UpdateVariantStockRequest(25, 10), ADMIN_ID)).isInstanceOf(ProductNotFoundException.class);

        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.setStockIfUnchanged(PRODUCT_ID, VARIANT_ID, 10, 25, NOW))
                .thenReturn(Optional.empty());
        when(productVariantRepository.findByIdAndProductId(VARIANT_ID, PRODUCT_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminProductVariantService.updateVariantStock(PRODUCT_ID, VARIANT_ID,
                new UpdateVariantStockRequest(25, 10), ADMIN_ID)).isInstanceOf(VariantNotFoundException.class);
    }

    @Test
    void statusChangeOfUnknownProductOrForeignVariantIsNotFound() {
        when(productRepository.existsById(PRODUCT_ID)).thenReturn(false);
        assertThatThrownBy(() -> adminProductVariantService.updateVariantStatus(PRODUCT_ID, VARIANT_ID,
                new UpdateActiveStatusRequest(true), ADMIN_ID)).isInstanceOf(ProductNotFoundException.class);

        when(productRepository.existsById(PRODUCT_ID)).thenReturn(true);
        when(productVariantRepository.updateVariantActive(PRODUCT_ID, VARIANT_ID, true, NOW))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminProductVariantService.updateVariantStatus(PRODUCT_ID, VARIANT_ID,
                new UpdateActiveStatusRequest(true), ADMIN_ID)).isInstanceOf(VariantNotFoundException.class);
    }
}
