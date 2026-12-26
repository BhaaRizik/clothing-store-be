package com.clothingstore.clothing_store_be.service.product;

import com.clothingstore.clothing_store_be.config.CatalogFilterProperties;
import com.clothingstore.clothing_store_be.config.I18nProperties;
import com.clothingstore.clothing_store_be.config.StoreProperties;
import com.clothingstore.clothing_store_be.constants.ProductFilterConstants;
import com.clothingstore.clothing_store_be.dto.product.ProductColorOptionResponse;
import com.clothingstore.clothing_store_be.dto.product.ProductFiltersResponse;
import com.clothingstore.clothing_store_be.mapper.product.ProductFilterMapper;
import com.clothingstore.clothing_store_be.model.product.ProductPriceRange;
import com.clothingstore.clothing_store_be.model.product.ProductSizeGroup;
import com.clothingstore.clothing_store_be.repository.product.ProductRepository;
import com.clothingstore.clothing_store_be.repository.product.ProductVariantRepository;
import com.clothingstore.clothing_store_be.service.category.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProductFilterService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final CategoryService categoryService;
    private final ProductFilterMapper productFilterMapper;
    private final CatalogFilterProperties catalogFilterProperties;
    private final StoreProperties storeProperties;
    private final I18nProperties i18nProperties;

    public ProductFiltersResponse getProductFilters(String categorySlug, String q, Locale locale) {
        Optional<String> categoryId = Optional.ofNullable(categorySlug)
                .map(slug -> categoryService.requireActiveCategory(slug).id());
        Optional<String> searchTerm = Optional.ofNullable(productFilterMapper.toSearchTerm(q));
        List<String> matchingProductIds = productRepository.findActiveProductIds(categoryId, searchTerm);
        if (matchingProductIds.isEmpty()) {
            return productFilterMapper.toProductFiltersResponse(List.of(), List.of(), Optional.empty(),
                    storeProperties);
        }
        List<String> orderedSizes = productVariantRepository.findAvailableSizes(matchingProductIds).stream()
                .distinct()
                .sorted(sizeDisplayOrder())
                .toList();
        List<ProductColorOptionResponse> orderedColors = productFilterMapper
                .toProductColorOptionResponses(productVariantRepository.findAvailableColors(matchingProductIds),
                        locale, i18nProperties)
                .stream()
                .sorted(colorDisplayOrder(locale))
                .toList();
        Optional<ProductPriceRange> priceRange = productRepository.findEffectivePriceRange(categoryId, searchTerm);
        return productFilterMapper.toProductFiltersResponse(orderedSizes, orderedColors, priceRange, storeProperties);
    }

    private Comparator<String> sizeDisplayOrder() {
        List<String> configuredSizeOrder = catalogFilterProperties.sizeOrder();
        Comparator<String> withinGroupOrder = (left, right) -> switch (sizeGroup(left, configuredSizeOrder)) {
            case CONFIGURED -> Integer.compare(configuredSizeOrder.indexOf(left),
                    configuredSizeOrder.indexOf(right));
            case NUMERIC -> new BigDecimal(left).compareTo(new BigDecimal(right));
            case OTHER -> String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder()).compare(left, right);
        };
        return Comparator.<String, ProductSizeGroup>comparing(size -> sizeGroup(size, configuredSizeOrder))
                .thenComparing(withinGroupOrder);
    }

    private ProductSizeGroup sizeGroup(String size, List<String> configuredSizeOrder) {
        if (configuredSizeOrder.contains(size)) {
            return ProductSizeGroup.CONFIGURED;
        }
        if (ProductFilterConstants.NUMERIC_SIZE_PATTERN.matcher(size).matches()) {
            return ProductSizeGroup.NUMERIC;
        }
        return ProductSizeGroup.OTHER;
    }

    private Comparator<ProductColorOptionResponse> colorDisplayOrder(Locale locale) {
        Collator localizedCollator = Collator.getInstance(locale);
        return Comparator.comparing(ProductColorOptionResponse::name, Comparator.<String>nullsLast(localizedCollator))
                .thenComparing(ProductColorOptionResponse::code, Comparator.nullsLast(Comparator.naturalOrder()));
    }
}
