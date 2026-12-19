package com.clothingstore.clothing_store_be.service.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.constants.DocumentFieldConstants;
import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.constants.LogMessages;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.common.UpdateActiveStatusRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductCreateRequest;
import com.clothingstore.clothing_store_be.dto.product.AdminProductDetailsResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductSummaryResponse;
import com.clothingstore.clothing_store_be.dto.product.AdminProductUpdateRequest;
import com.clothingstore.clothing_store_be.exception.category.CategoryNotFoundException;
import com.clothingstore.clothing_store_be.exception.product.ProductNotActivatableException;
import com.clothingstore.clothing_store_be.exception.product.ProductNotFoundException;
import com.clothingstore.clothing_store_be.exception.product.ProductSlugExistsException;
import com.clothingstore.clothing_store_be.mapper.product.AdminProductMapper;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductVariantStats;
import com.clothingstore.clothing_store_be.repository.category.CategoryRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminProductService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final CategoryRepository categoryRepository;
    private final AdminProductMapper adminProductMapper;
    private final StoreProperties storeProperties;
    private final I18nProperties i18nProperties;
    private final Clock clock;

    public PageResponse<AdminProductSummaryResponse> listProducts(String q, String categoryId, Boolean active,
            int page, int size, Locale locale) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC,
                DocumentFieldConstants.UPDATED_AT, DocumentFieldConstants.ID));
        Page<Product> productPage = productRepository.findProductsByAdminFilter(
                adminProductMapper.toAdminProductFilter(q, categoryId, active), pageRequest);
        List<String> categoryIds = productPage.getContent().stream()
                .map(Product::categoryId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<String, Category> categoriesById = categoryRepository.findAllById(categoryIds).stream()
                .collect(Collectors.toMap(Category::id, Function.identity()));
        List<String> productIds = productPage.getContent().stream().map(Product::id).toList();
        Map<String, ProductVariantStats> variantStatsByProductId = productVariantRepository.findVariantStats(productIds)
                .stream()
                .collect(Collectors.toMap(ProductVariantStats::productId, Function.identity()));
        return adminProductMapper.toAdminProductSummaryPageResponse(productPage, categoriesById,
                variantStatsByProductId, storeProperties, locale, i18nProperties);
    }

    public AdminProductDetailsResponse getProduct(String productId) {
        return toAdminProductDetailsResponse(findProduct(productId));
    }

    public AdminProductDetailsResponse createProduct(AdminProductCreateRequest createRequest, String adminUserId) {
        if (!categoryRepository.existsById(createRequest.categoryId())) {
            throw new CategoryNotFoundException();
        }
        if (productRepository.existsBySlug(createRequest.slug())) {
            log.info(LogMessages.ADMIN_PRODUCT_SLUG_REJECTED, adminUserId);
            throw new ProductSlugExistsException();
        }
        Product createdProduct;
        try {
            createdProduct = productRepository.insert(adminProductMapper.toProduct(createRequest, clock.instant()));
        } catch (DuplicateKeyException duplicateSlug) {
            log.info(LogMessages.ADMIN_PRODUCT_SLUG_REJECTED, adminUserId);
            throw new ProductSlugExistsException();
        }
        log.info(LogMessages.ADMIN_PRODUCT_CREATED, createdProduct.id(), adminUserId);
        return adminProductMapper.toAdminProductDetailsResponse(createdProduct, List.of(), storeProperties);
    }

    public AdminProductDetailsResponse updateProduct(String productId, AdminProductUpdateRequest updateRequest,
            String adminUserId) {
        Product product = findProduct(productId);
        Category targetCategory = categoryRepository.findById(updateRequest.categoryId())
                .orElseThrow(CategoryNotFoundException::new);
        if (product.active() && !targetCategory.active()) {
            log.info(LogMessages.ADMIN_PRODUCT_CATEGORY_CHANGE_REJECTED, productId, adminUserId);
            throw new ProductNotActivatableException(ErrorMessages.PRODUCT_CATEGORY_INACTIVE_DETAIL);
        }
        Product updatedProduct = productRepository.updateProductDetails(productId,
                        adminProductMapper.toProductDetailsUpdate(updateRequest, clock.instant()))
                .orElseThrow(ProductNotFoundException::new);
        log.info(LogMessages.ADMIN_PRODUCT_UPDATED, productId, adminUserId);
        return toAdminProductDetailsResponse(updatedProduct);
    }

    public AdminProductDetailsResponse updateProductStatus(String productId, UpdateActiveStatusRequest statusRequest,
            String adminUserId) {
        Product product = findProduct(productId);
        boolean active = statusRequest.active();
        if (active && !isActivatable(product)) {
            log.info(LogMessages.ADMIN_PRODUCT_ACTIVATION_REJECTED, productId, adminUserId);
            throw new ProductNotActivatableException(ErrorMessages.PRODUCT_NOT_ACTIVATABLE_DETAIL);
        }
        Product updatedProduct = productRepository.updateProductActive(productId, active, clock.instant())
                .orElseThrow(ProductNotFoundException::new);
        log.info(LogMessages.ADMIN_PRODUCT_STATUS_CHANGED, productId, active, adminUserId);
        return toAdminProductDetailsResponse(updatedProduct);
    }

    private boolean isActivatable(Product product) {
        boolean categoryActive = Optional.ofNullable(product.categoryId())
                .flatMap(categoryRepository::findById)
                .map(Category::active)
                .orElse(false);
        return categoryActive && productVariantRepository.existsByProductIdAndActiveTrue(product.id());
    }

    private Product findProduct(String productId) {
        return productRepository.findById(productId).orElseThrow(ProductNotFoundException::new);
    }

    private AdminProductDetailsResponse toAdminProductDetailsResponse(Product product) {
        return adminProductMapper.toAdminProductDetailsResponse(product,
                productVariantRepository.findByProductIdOrderByDisplayOrderAscIdAsc(product.id()), storeProperties);
    }
}
