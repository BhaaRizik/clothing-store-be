package com.clothingstore.clothing_store_be.repository.product;

import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface ProductVariantStockRepository {

    boolean decrementStockIfAvailable(String variantId, int quantity, Instant updatedAt);

    void restoreStock(String variantId, int quantity, Instant updatedAt);
}
