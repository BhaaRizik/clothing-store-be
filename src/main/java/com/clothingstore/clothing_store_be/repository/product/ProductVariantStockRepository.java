package com.clothingstore.clothing_store_be.repository.product;

import com.clothingstore.clothing_store_be.model.product.ProductVariant;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface ProductVariantStockRepository {

    boolean decrementStockIfAvailable(String variantId, int quantity, Instant updatedAt);

    void restoreStock(String variantId, int quantity, Instant updatedAt);

    Optional<ProductVariant> setStockIfUnchanged(String productId, String variantId, int expectedStockQuantity,
            int stockQuantity, Instant updatedAt);
}
