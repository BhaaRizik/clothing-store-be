package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import com.clothingstore.clothing_store_be.model.product.ProductVariantDetailsUpdate;
import com.clothingstore.clothing_store_be.model.product.ProductVariantStats;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductVariantAdminRepository {

    List<ProductVariantStats> findVariantStats(List<String> productIds);

    boolean existsVariantWithOptions(String productId, Optional<String> size, String colorCode,
            Optional<String> excludedVariantId);

    Optional<ProductVariant> updateVariantDetails(String productId, String variantId,
            ProductVariantDetailsUpdate variantDetailsUpdate);

    Optional<ProductVariant> updateVariantActive(String productId, String variantId, boolean active,
            Instant updatedAt);
}
