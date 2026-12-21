package com.clothingstore.clothing_store_be.service.product;

import com.clothingstore.clothing_store_be.constants.IndexNameConstants;
import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductVariantUpdateRequest;
import com.clothingstore.clothing_store_be.dto.product.UpdateVariantStockRequest;
import com.clothingstore.clothing_store_be.exception.product.ProductNotFoundException;
import com.clothingstore.clothing_store_be.exception.product.SkuExistsException;
import com.clothingstore.clothing_store_be.exception.product.StockConflictException;
import com.clothingstore.clothing_store_be.exception.product.VariantAlreadyExistsException;
import com.clothingstore.clothing_store_be.exception.product.VariantNotFoundException;
import com.clothingstore.clothing_store_be.mapper.product.AdminProductVariantMapper;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.repository.product.ProductRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Optional;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminProductVariantService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final AdminProductVariantMapper adminProductVariantMapper;
    private final Clock clock;

    public AdminProductVariantResponse createVariant(String productId, AdminProductVariantCreateRequest createRequest,
            String adminUserId) {
        requireProduct(productId);
        requireUniqueOptions(productId, Optional.ofNullable(createRequest.size()), createRequest.color().code(),
                Optional.empty(), adminUserId);
        if (productVariantRepository.existsBySku(createRequest.sku())) {
            throw skuConflict(productId, adminUserId);
        }
        ProductVariant createdVariant = translateDuplicateVariant(productId, adminUserId,
                () -> productVariantRepository.insert(
                        adminProductVariantMapper.toProductVariant(productId, createRequest, clock.instant())));
        log.info(LogMessages.ADMIN_VARIANT_CREATED, createdVariant.id(), productId, adminUserId);
        return adminProductVariantMapper.toAdminProductVariantResponse(createdVariant);
    }

    public AdminProductVariantResponse updateVariant(String productId, String variantId,
            AdminProductVariantUpdateRequest updateRequest, String adminUserId) {
        requireProduct(productId);
        requireVariantOfProduct(productId, variantId);
        requireUniqueOptions(productId, Optional.ofNullable(updateRequest.size()), updateRequest.color().code(),
                Optional.of(variantId), adminUserId);
        if (productVariantRepository.existsBySkuAndIdNot(updateRequest.sku(), variantId)) {
            throw skuConflict(productId, adminUserId);
        }
        ProductVariant updatedVariant = translateDuplicateVariant(productId, adminUserId,
                () -> productVariantRepository.updateVariantDetails(productId, variantId,
                                adminProductVariantMapper.toProductVariantDetailsUpdate(updateRequest, clock.instant()))
                        .orElseThrow(VariantNotFoundException::new));
        log.info(LogMessages.ADMIN_VARIANT_UPDATED, variantId, productId, adminUserId);
        return adminProductVariantMapper.toAdminProductVariantResponse(updatedVariant);
    }

    public AdminProductVariantResponse updateVariantStatus(String productId, String variantId,
            UpdateActiveStatusRequest statusRequest, String adminUserId) {
        requireProduct(productId);
        boolean active = statusRequest.active();
        ProductVariant updatedVariant = productVariantRepository.updateVariantActive(productId, variantId, active,
                        clock.instant())
                .orElseThrow(VariantNotFoundException::new);
        log.info(LogMessages.ADMIN_VARIANT_STATUS_CHANGED, variantId, productId, active, adminUserId);
        return adminProductVariantMapper.toAdminProductVariantResponse(updatedVariant);
    }

    public AdminProductVariantResponse updateVariantStock(String productId, String variantId,
            UpdateVariantStockRequest stockRequest, String adminUserId) {
        requireProduct(productId);
        int expectedStockQuantity = stockRequest.expectedStockQuantity();
        int stockQuantity = stockRequest.stockQuantity();
        ProductVariant updatedVariant = productVariantRepository.setStockIfUnchanged(productId, variantId,
                        expectedStockQuantity, stockQuantity, clock.instant())
                .orElseThrow(() -> stockUpdateFailure(productId, variantId, expectedStockQuantity, adminUserId));
        log.info(LogMessages.ADMIN_VARIANT_STOCK_UPDATED, variantId, productId, expectedStockQuantity, stockQuantity,
                adminUserId);
        return adminProductVariantMapper.toAdminProductVariantResponse(updatedVariant);
    }

    private RuntimeException stockUpdateFailure(String productId, String variantId, int expectedStockQuantity,
            String adminUserId) {
        Optional<Integer> currentStockQuantity = productVariantRepository.findByIdAndProductId(variantId, productId)
                .map(variant -> Optional.ofNullable(variant.stockQuantity()).orElse(0));
        if (currentStockQuantity.isEmpty()) {
            return new VariantNotFoundException();
        }
        log.info(LogMessages.ADMIN_VARIANT_STOCK_CONFLICT, variantId, productId, adminUserId, expectedStockQuantity,
                currentStockQuantity.get());
        return new StockConflictException(currentStockQuantity.get());
    }

    private void requireProduct(String productId) {
        if (!productRepository.existsById(productId)) {
            throw new ProductNotFoundException();
        }
    }

    private void requireVariantOfProduct(String productId, String variantId) {
        if (productVariantRepository.findByIdAndProductId(variantId, productId).isEmpty()) {
            throw new VariantNotFoundException();
        }
    }

    private void requireUniqueOptions(String productId, Optional<String> size, String colorCode,
            Optional<String> excludedVariantId, String adminUserId) {
        if (productVariantRepository.existsVariantWithOptions(productId, size, colorCode, excludedVariantId)) {
            throw optionsConflict(productId, adminUserId);
        }
    }

    private ProductVariant translateDuplicateVariant(String productId, String adminUserId,
            Supplier<ProductVariant> variantWrite) {
        try {
            return variantWrite.get();
        } catch (DuplicateKeyException duplicateVariant) {
            Optional<String> duplicateMessage = Optional.ofNullable(duplicateVariant.getMessage());
            if (duplicateMessage.filter(message -> message.contains(IndexNameConstants.PRODUCT_VARIANT_OPTIONS_INDEX))
                    .isPresent()) {
                throw optionsConflict(productId, adminUserId);
            }
            if (duplicateMessage.filter(message -> message.contains(IndexNameConstants.PRODUCT_VARIANT_SKU_INDEX))
                    .isPresent()) {
                throw skuConflict(productId, adminUserId);
            }
            throw duplicateVariant;
        }
    }

    private VariantAlreadyExistsException optionsConflict(String productId, String adminUserId) {
        log.info(LogMessages.ADMIN_VARIANT_OPTIONS_REJECTED, productId, adminUserId);
        return new VariantAlreadyExistsException();
    }

    private SkuExistsException skuConflict(String productId, String adminUserId) {
        log.info(LogMessages.ADMIN_VARIANT_SKU_REJECTED, productId, adminUserId);
        return new SkuExistsException();
    }
}
