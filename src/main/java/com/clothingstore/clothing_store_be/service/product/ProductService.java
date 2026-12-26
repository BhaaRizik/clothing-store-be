package com.clothingstore.clothing_store_be.service.product;

import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.dto.common.PageResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductCardResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductDetailsResponse;
import com.clothingstore.clothing_store_be.exception.product.ProductNotFoundException;
import com.clothingstore.clothing_store_be.mapper.product.ProductMapper;
import com.clothingstore.clothing_store_be.mapper.product.ProductSortMapper;
import com.clothingstore.clothing_store_be.model.category.Category;
import com.clothingstore.clothing_store_be.model.product.Product;
import com.clothingstore.clothing_store_be.model.product.ProductFilter;
import com.clothingstore.clothing_store_be.model.product.ProductSort;
import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.repository.product.ProductRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
import com.clothingstore.clothing_store_be.service.category.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final CategoryService categoryService;
    private final ProductMapper productMapper;
    private final ProductSortMapper productSortMapper;
    private final StoreProperties storeProperties;
    private final I18nProperties i18nProperties;

    public PageResponse<ProductCardResponse> listProducts(String categorySlug, Boolean featured,
            ProductFilter productFilter, int page, int size, ProductSort sort, Locale locale) {
        Optional<String> categoryId = Optional.ofNullable(categorySlug)
                .map(slug -> categoryService.requireActiveCategory(slug).id());
        Optional<List<String>> variantMatchedProductIds = findVariantMatchedProductIds(productFilter);
        PageRequest pageRequest = PageRequest.of(page, size,
                productSortMapper.toLocalizedSort(sort, locale, i18nProperties));
        return productMapper.toProductCardPageResponse(
                productRepository.findActiveProductsByFilters(categoryId, Optional.ofNullable(featured), productFilter,
                        variantMatchedProductIds, pageRequest),
                storeProperties, locale, i18nProperties);
    }

    public ProductDetailsResponse getProduct(String slug, Locale locale) {
        Product product = productRepository.findBySlugAndActiveTrue(slug).orElseThrow(ProductNotFoundException::new);
        Category category = categoryService.findCategoryById(product.categoryId())
                .orElseThrow(() -> new IllegalStateException(
                        ErrorMessages.MISSING_PRODUCT_CATEGORY_FORMAT.formatted(product.id())));
        List<ProductVariant> variants = productVariantRepository
                .findByProductIdAndActiveTrueOrderByDisplayOrderAscIdAsc(product.id());
        return productMapper.toProductDetailsResponse(product, category, variants, storeProperties, locale,
                i18nProperties);
    }

    private Optional<List<String>> findVariantMatchedProductIds(ProductFilter productFilter) {
        List<String> selectedSizes = Optional.ofNullable(productFilter.sizes()).orElseGet(List::of);
        List<String> selectedColors = Optional.ofNullable(productFilter.colors()).orElseGet(List::of);
        if (selectedSizes.isEmpty() && selectedColors.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(productVariantRepository.findProductIdsWithAvailableVariants(selectedSizes, selectedColors));
    }
}
